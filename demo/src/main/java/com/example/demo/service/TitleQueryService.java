package com.example.demo.service;

import com.example.demo.domain.Person;
import com.example.demo.domain.Rating;
import com.example.demo.domain.Title;
import com.example.demo.dto.BestTitleByYearResponse;
import com.example.demo.dto.PageResponse;
import com.example.demo.dto.TitleResponse;
import com.example.demo.exception.DatasetNotLoadedException;
import com.example.demo.metrics.QueryMetrics;
import com.example.demo.repository.ImdbDataStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class TitleQueryService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ImdbDataStore dataStore;
    private final QueryMetrics queryMetrics;

    public PageResponse<TitleResponse> findDirectorWriterAliveTitles(int page, int size) {
        return queryMetrics.record("director-writer-alive", () -> {
            ensureLoaded();
            List<TitleResponse> allResults = new ArrayList<>();
            for (ImdbDataStore.DirectorWriterAliveEntry entry : dataStore.getDirectorWriterAliveEntries()) {
                Title title = dataStore.getTitle(entry.tconst());
                Person person = dataStore.getPerson(entry.nconst());
                if (title != null && person != null) {
                    allResults.add(TitleResponse.fromTitleWithPerson(title, person));
                }
            }
            return PageResponse.of(allResults, page, normalizePageSize(size));
        });
    }

    public PageResponse<TitleResponse> findSharedActorTitles(String actorOne, String actorTwo, int page, int size) {
        return queryMetrics.record("shared-actors", () -> {
            ensureLoaded();
            String resolvedActorOne = resolveActorReference(actorOne, "actor1");
            String resolvedActorTwo = resolveActorReference(actorTwo, "actor2");
            validateActorIds(resolvedActorOne, resolvedActorTwo);

            Set<String> firstActorTitles = dataStore.getTitlesForActor(resolvedActorOne);
            Set<String> secondActorTitles = dataStore.getTitlesForActor(resolvedActorTwo);

            Set<String> sharedTitles = new HashSet<>(firstActorTitles);
            sharedTitles.retainAll(secondActorTitles);

            List<TitleResponse> allResults = new ArrayList<>();
            for (String tconst : sharedTitles) {
                Title title = dataStore.getTitle(tconst);
                if (title != null) {
                    allResults.add(TitleResponse.fromTitle(title));
                }
            }

            allResults.sort(Comparator
                    .comparing(TitleResponse::getStartYear, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(TitleResponse::getPrimaryTitle, String.CASE_INSENSITIVE_ORDER));
            return PageResponse.of(allResults, page, normalizePageSize(size));
        });
    }

    public PageResponse<BestTitleByYearResponse> findBestTitlesByGenrePerYear(String genre, int page, int size) {
        return queryMetrics.record("best-by-genre", () -> {
            ensureLoaded();
            if (genre == null || genre.isBlank()) {
                throw new IllegalArgumentException("genre must not be blank");
            }

            List<BestTitleByYearResponse> allResults = new ArrayList<>();
            for (Map.Entry<Integer, String> entry : dataStore.getBestTitlesByYearForGenre(genre).entrySet()) {
                Title title = dataStore.getTitle(entry.getValue());
                if (title == null) {
                    continue;
                }
                Rating rating = dataStore.getRating(title.getTconst());
                TitleResponse titleResponse = rating == null
                        ? TitleResponse.fromTitle(title)
                        : TitleResponse.fromTitleWithRating(title, rating);
                allResults.add(BestTitleByYearResponse.builder()
                        .year(entry.getKey())
                        .title(titleResponse)
                        .build());
            }
            return PageResponse.of(allResults, page, normalizePageSize(size));
        });
    }

    private String resolveActorReference(String value, String parameterName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(parameterName + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.startsWith("nm")) {
            return trimmed;
        }

        List<String> matches = dataStore.findPersonIdsByExactName(trimmed);
        if (matches.isEmpty()) {
            throw new IllegalArgumentException("No actor found for " + parameterName + ": " + trimmed);
        }
        if (matches.size() > 1) {
            throw new IllegalArgumentException(
                    "Multiple actors match " + parameterName + ": " + trimmed + ". Use nconst instead."
            );
        }
        return matches.getFirst();
    }

    private int normalizePageSize(int size) {
        if (size <= 0) {
            return 20;
        }
        return Math.min(size, MAX_PAGE_SIZE);
    }

    private void validateActorIds(String actorOne, String actorTwo) {
        if (actorOne.equals(actorTwo)) {
            throw new IllegalArgumentException("actor1 and actor2 must be different");
        }
    }

    private void ensureLoaded() {
        if (!dataStore.isLoaded()) {
            throw new DatasetNotLoadedException();
        }
    }
}
