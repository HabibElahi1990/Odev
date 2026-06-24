package com.example.demo.dto;

import com.example.demo.importing.ImdbImportService;
import com.example.demo.repository.ImdbDataStore;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ImportResponse {
    String state;
    String message;
    long durationMs;
    ImdbDataStore.ImportStats stats;

    public static ImportResponse fromStatus(ImdbImportService.ImportStatus status) {
        return ImportResponse.builder()
                .state(status.state())
                .message(status.message())
                .durationMs(status.durationMs())
                .stats(status.stats())
                .build();
    }
}
