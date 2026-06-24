package com.example.demo.repository;

import com.example.demo.domain.Crew;
import com.example.demo.domain.Person;
import com.example.demo.domain.Rating;
import com.example.demo.domain.Title;
import com.example.demo.importing.TsvParser;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class SnapshotIndexBuilder {

    private SnapshotIndexBuilder() {
    }

    static List<ImdbDataStore.DirectorWriterAliveEntry> buildDirectorWriterAliveIndex(
            Map<String, Crew> crews,
            Map<String, Title> titles,
            Map<String, Person> persons
    ) {
        List<ImdbDataStore.DirectorWriterAliveEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Crew> entry : crews.entrySet()) {
            Title title = titles.get(entry.getKey());
            if (title == null) {
                continue;
            }
            for (String personId : intersect(entry.getValue().getDirectors(), entry.getValue().getWriters())) {
                Person person = persons.get(personId);
                if (person != null && person.isAlive()) {
                    entries.add(new ImdbDataStore.DirectorWriterAliveEntry(title.getTconst(), person.getNconst()));
                }
            }
        }
        entries.sort(Comparator.comparing(
                e -> titles.get(e.tconst()).getPrimaryTitle(),
                String.CASE_INSENSITIVE_ORDER
        ));
        return List.copyOf(entries);
    }

    static Map<String, Map<Integer, String>> buildBestTitleByGenreYearIndex(
            Map<String, Title> titles,
            Map<String, Rating> ratings
    ) {
        Map<String, Map<Integer, String>> index = new HashMap<>();
        for (Title title : titles.values()) {
            if (title.getStartYear() == null || title.getGenres().length == 0) {
                continue;
            }
            Rating rating = ratings.get(title.getTconst());
            if (rating == null) {
                continue;
            }
            for (String genre : title.getGenres()) {
                String normalizedGenre = normalizeName(genre);
                index.computeIfAbsent(normalizedGenre, key -> new TreeMap<>())
                        .merge(
                                title.getStartYear(),
                                title.getTconst(),
                                (currentTconst, candidateTconst) -> pickBetterTitle(
                                        titles.get(currentTconst),
                                        ratings.get(currentTconst),
                                        titles.get(candidateTconst),
                                        ratings.get(candidateTconst)
                                )
                        );
            }
        }
        Map<String, Map<Integer, String>> immutable = new HashMap<>();
        for (Map.Entry<String, Map<Integer, String>> entry : index.entrySet()) {
            immutable.put(entry.getKey(), Map.copyOf(entry.getValue()));
        }
        return Map.copyOf(immutable);
    }

    static Map<String, List<String>> buildPersonNameIndex(Map<String, Person> persons) {
        Map<String, List<String>> index = new HashMap<>();
        for (Person person : persons.values()) {
            String normalizedName = normalizeName(person.getPrimaryName());
            index.computeIfAbsent(normalizedName, key -> new ArrayList<>()).add(person.getNconst());
        }
        Map<String, List<String>> immutable = new HashMap<>();
        for (Map.Entry<String, List<String>> entry : index.entrySet()) {
            immutable.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        return Map.copyOf(immutable);
    }

    private static String pickBetterTitle(
            Title currentTitle,
            Rating currentRating,
            Title candidateTitle,
            Rating candidateRating
    ) {
        if (currentTitle == null || currentRating == null) {
            return candidateTitle.getTconst();
        }
        if (candidateTitle == null || candidateRating == null) {
            return currentTitle.getTconst();
        }

        int ratingCompare = Double.compare(candidateRating.getAverageRating(), currentRating.getAverageRating());
        if (ratingCompare != 0) {
            return ratingCompare > 0 ? candidateTitle.getTconst() : currentTitle.getTconst();
        }

        int votesCompare = Integer.compare(candidateRating.getNumVotes(), currentRating.getNumVotes());
        return votesCompare > 0 ? candidateTitle.getTconst() : currentTitle.getTconst();
    }

    private static Set<String> intersect(String[] left, String[] right) {
        Set<String> intersection = new HashSet<>(Arrays.asList(left));
        intersection.retainAll(Arrays.asList(right));
        intersection.remove(TsvParser.NULL_VALUE);
        return intersection;
    }

    static String normalizeName(String value) {
        return value.trim().toLowerCase(Locale.ROOT);
    }
}
