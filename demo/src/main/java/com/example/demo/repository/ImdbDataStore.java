package com.example.demo.repository;

import com.example.demo.domain.Crew;
import com.example.demo.domain.Person;
import com.example.demo.domain.Principal;
import com.example.demo.domain.Rating;
import com.example.demo.domain.Title;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class ImdbDataStore {

    private final AtomicReference<DataSnapshot> snapshot = new AtomicReference<>(DataSnapshot.empty());

    public boolean isLoaded() {
        return snapshot.get().loaded;
    }

    public void replace(DataSnapshot newSnapshot) {
        snapshot.set(newSnapshot);
    }

    public void clear() {
        snapshot.set(DataSnapshot.empty());
    }

    public Title getTitle(String tconst) {
        return snapshot.get().titles.get(tconst);
    }

    public Person getPerson(String nconst) {
        return snapshot.get().persons.get(nconst);
    }

    public Crew getCrew(String tconst) {
        return snapshot.get().crews.get(tconst);
    }

    public Rating getRating(String tconst) {
        return snapshot.get().ratings.get(tconst);
    }

    public List<Principal> getPrincipals(String tconst) {
        return snapshot.get().principalsByTitle.getOrDefault(tconst, List.of());
    }

    public Set<String> getTitlesForActor(String nconst) {
        return snapshot.get().titlesByActor.getOrDefault(nconst, Set.of());
    }

    public List<DirectorWriterAliveEntry> getDirectorWriterAliveEntries() {
        return snapshot.get().directorWriterAliveEntries;
    }

    public Map<Integer, String> getBestTitlesByYearForGenre(String genre) {
        return snapshot.get().bestTitleByGenreYear.getOrDefault(
                SnapshotIndexBuilder.normalizeName(genre),
                Map.of()
        );
    }

    public List<String> findPersonIdsByExactName(String name) {
        return snapshot.get().personIdsByName.getOrDefault(
                SnapshotIndexBuilder.normalizeName(name),
                List.of()
        );
    }

    public List<String> searchPersonIdsByNamePrefix(String namePrefix, int limit) {
        String normalizedPrefix = SnapshotIndexBuilder.normalizeName(namePrefix);
        List<String> exactMatches = snapshot.get().personIdsByName.getOrDefault(normalizedPrefix, List.of());
        if (!exactMatches.isEmpty()) {
            return exactMatches.size() <= limit ? exactMatches : exactMatches.subList(0, limit);
        }

        List<String> matches = new ArrayList<>();
        for (Map.Entry<String, List<String>> entry : snapshot.get().personIdsByName.entrySet()) {
            if (entry.getKey().startsWith(normalizedPrefix)) {
                matches.addAll(entry.getValue());
                if (matches.size() >= limit) {
                    return matches.subList(0, limit);
                }
            }
        }
        return matches;
    }

    public Map<String, Title> getAllTitles() {
        return snapshot.get().titles;
    }

    public Map<String, Person> getAllPersons() {
        return snapshot.get().persons;
    }

    public Map<String, Crew> getAllCrews() {
        return snapshot.get().crews;
    }

    public Map<String, Rating> getAllRatings() {
        return snapshot.get().ratings;
    }

    public Map<String, List<Principal>> getAllPrincipalsByTitle() {
        return snapshot.get().principalsByTitle;
    }

    public ImportStats getStats() {
        DataSnapshot data = snapshot.get();
        return new ImportStats(
                data.titles.size(),
                data.persons.size(),
                data.crews.size(),
                data.ratings.size(),
                data.principalsByTitle.values().stream().mapToInt(List::size).sum(),
                data.loaded
        );
    }

    public record DirectorWriterAliveEntry(String tconst, String nconst) {
    }

    @Getter
    public static final class DataSnapshot {
        private final Map<String, Title> titles;
        private final Map<String, Person> persons;
        private final Map<String, Crew> crews;
        private final Map<String, Rating> ratings;
        private final Map<String, List<Principal>> principalsByTitle;
        private final Map<String, Set<String>> titlesByActor;
        private final List<DirectorWriterAliveEntry> directorWriterAliveEntries;
        private final Map<String, Map<Integer, String>> bestTitleByGenreYear;
        private final Map<String, List<String>> personIdsByName;
        private final boolean loaded;

        private DataSnapshot(
                Map<String, Title> titles,
                Map<String, Person> persons,
                Map<String, Crew> crews,
                Map<String, Rating> ratings,
                Map<String, List<Principal>> principalsByTitle,
                Map<String, Set<String>> titlesByActor,
                List<DirectorWriterAliveEntry> directorWriterAliveEntries,
                Map<String, Map<Integer, String>> bestTitleByGenreYear,
                Map<String, List<String>> personIdsByName,
                boolean loaded
        ) {
            this.titles = titles;
            this.persons = persons;
            this.crews = crews;
            this.ratings = ratings;
            this.principalsByTitle = principalsByTitle;
            this.titlesByActor = titlesByActor;
            this.directorWriterAliveEntries = directorWriterAliveEntries;
            this.bestTitleByGenreYear = bestTitleByGenreYear;
            this.personIdsByName = personIdsByName;
            this.loaded = loaded;
        }

        static DataSnapshot empty() {
            return new DataSnapshot(
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    Map.of(),
                    List.of(),
                    Map.of(),
                    Map.of(),
                    false
            );
        }

        static DataSnapshot of(
                Map<String, Title> titles,
                Map<String, Person> persons,
                Map<String, Crew> crews,
                Map<String, Rating> ratings,
                Map<String, List<Principal>> principalsByTitle
        ) {
            Map<String, Set<String>> titlesByActor = buildActorIndex(principalsByTitle);
            List<DirectorWriterAliveEntry> directorWriterAliveEntries =
                    SnapshotIndexBuilder.buildDirectorWriterAliveIndex(crews, titles, persons);
            Map<String, Map<Integer, String>> bestTitleByGenreYear =
                    SnapshotIndexBuilder.buildBestTitleByGenreYearIndex(titles, ratings);
            Map<String, List<String>> personIdsByName =
                    SnapshotIndexBuilder.buildPersonNameIndex(persons);

            return new DataSnapshot(
                    Collections.unmodifiableMap(titles),
                    Collections.unmodifiableMap(persons),
                    Collections.unmodifiableMap(crews),
                    Collections.unmodifiableMap(ratings),
                    Collections.unmodifiableMap(principalsByTitle),
                    Collections.unmodifiableMap(titlesByActor),
                    directorWriterAliveEntries,
                    bestTitleByGenreYear,
                    personIdsByName,
                    true
            );
        }

        private static Map<String, Set<String>> buildActorIndex(Map<String, List<Principal>> principalsByTitle) {
            Map<String, Set<String>> index = new HashMap<>();
            for (Map.Entry<String, List<Principal>> entry : principalsByTitle.entrySet()) {
                String tconst = entry.getKey();
                for (Principal principal : entry.getValue()) {
                    if (principal.isActor()) {
                        index.computeIfAbsent(principal.getNconst(), key -> new HashSet<>()).add(tconst);
                    }
                }
            }
            Map<String, Set<String>> immutable = new HashMap<>();
            for (Map.Entry<String, Set<String>> entry : index.entrySet()) {
                immutable.put(entry.getKey(), Set.copyOf(entry.getValue()));
            }
            return immutable;
        }
    }

    public static class MutableBuilder {
        private final Map<String, Title> titles = new ConcurrentHashMap<>();
        private final Map<String, Person> persons = new ConcurrentHashMap<>();
        private final Map<String, Crew> crews = new ConcurrentHashMap<>();
        private final Map<String, Rating> ratings = new ConcurrentHashMap<>();
        private final Map<String, List<Principal>> principalsByTitle = new ConcurrentHashMap<>();

        public void addTitle(Title title) {
            titles.put(title.getTconst(), title);
        }

        public void addPerson(Person person) {
            persons.put(person.getNconst(), person);
        }

        public void addCrew(Crew crew) {
            crews.put(crew.getTconst(), crew);
        }

        public void addRating(Rating rating) {
            ratings.put(rating.getTconst(), rating);
        }

        public void addPrincipal(Principal principal) {
            principalsByTitle
                    .computeIfAbsent(principal.getTconst(), key -> Collections.synchronizedList(new ArrayList<>()))
                    .add(principal);
        }

        public DataSnapshot build() {
            Map<String, List<Principal>> copiedPrincipals = new HashMap<>();
            for (Map.Entry<String, List<Principal>> entry : principalsByTitle.entrySet()) {
                copiedPrincipals.put(entry.getKey(), List.copyOf(entry.getValue()));
            }
            return DataSnapshot.of(
                    new HashMap<>(titles),
                    new HashMap<>(persons),
                    new HashMap<>(crews),
                    new HashMap<>(ratings),
                    copiedPrincipals
            );
        }
    }

    public record ImportStats(
            int titleCount,
            int personCount,
            int crewCount,
            int ratingCount,
            int principalCount,
            boolean loaded
    ) {
    }
}
