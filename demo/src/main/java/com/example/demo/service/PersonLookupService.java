package com.example.demo.service;

import com.example.demo.dto.PersonResponse;
import com.example.demo.exception.DatasetNotLoadedException;
import com.example.demo.repository.ImdbDataStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PersonLookupService {

    private static final int MAX_SEARCH_LIMIT = 50;

    private final ImdbDataStore dataStore;

    public List<PersonResponse> searchByName(String name, int limit) {
        ensureLoaded();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        int safeLimit = Math.min(Math.max(limit, 1), MAX_SEARCH_LIMIT);
        List<String> personIds = dataStore.searchPersonIdsByNamePrefix(name, safeLimit);
        List<PersonResponse> results = new ArrayList<>();
        for (String personId : personIds) {
            var person = dataStore.getPerson(personId);
            if (person != null) {
                results.add(PersonResponse.fromPerson(person));
            }
        }
        return results;
    }

    private void ensureLoaded() {
        if (!dataStore.isLoaded()) {
            throw new DatasetNotLoadedException();
        }
    }
}
