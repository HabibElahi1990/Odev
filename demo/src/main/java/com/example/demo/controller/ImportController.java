package com.example.demo.controller;

import com.example.demo.dto.ImportResponse;
import com.example.demo.importing.ImdbImportService;
import com.example.demo.repository.ImdbDataStore;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/import")
@RequiredArgsConstructor
public class ImportController {

    private final ImdbImportService importService;
    private final ImdbDataStore dataStore;

    @PostMapping
    public ResponseEntity<ImportResponse> importDataset() {
        ImdbImportService.ImportStatus status = importService.triggerImportAsync();
        HttpStatus httpStatus = switch (status.state()) {
            case "ALREADY_LOADED" -> HttpStatus.OK;
            case "IN_PROGRESS" -> HttpStatus.ACCEPTED;
            default -> HttpStatus.ACCEPTED;
        };
        return ResponseEntity.status(httpStatus).body(ImportResponse.fromStatus(status));
    }

    @GetMapping("/status")
    public ImportResponse status() {
        if (importService.isImportInProgress()) {
            return ImportResponse.builder()
                    .state("IN_PROGRESS")
                    .message("Dataset import is currently running")
                    .durationMs(0)
                    .stats(dataStore.getStats())
                    .build();
        }
        return ImportResponse.fromStatus(importService.getLastStatus());
    }

    @GetMapping("/stats")
    public ImdbDataStore.ImportStats stats() {
        return dataStore.getStats();
    }
}
