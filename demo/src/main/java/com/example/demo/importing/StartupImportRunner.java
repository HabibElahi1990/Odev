package com.example.demo.importing;

import com.example.demo.config.ImdbProperties;
import com.example.demo.repository.ImdbDataStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class StartupImportRunner {

    private final ImdbProperties properties;
    private final ImdbImportService importService;
    private final ImdbDataStore dataStore;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (properties.isImportOnStartup() && !dataStore.isLoaded()) {
            log.info("imdb.import-on-startup=true, triggering dataset import");
            importService.importDatasetSync();
        }
    }
}
