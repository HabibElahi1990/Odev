package com.example.demo.importing;

import com.example.demo.config.ImdbProperties;
import com.example.demo.domain.Crew;
import com.example.demo.domain.Person;
import com.example.demo.domain.Principal;
import com.example.demo.domain.Rating;
import com.example.demo.domain.Title;
import com.example.demo.repository.ImdbDataStore;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImdbImportService {

    private final ImdbProperties properties;
    private final ImdbDataStore dataStore;
    private final TaskExecutor importTaskExecutor;
    private final MeterRegistry meterRegistry;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    private final AtomicBoolean importInProgress = new AtomicBoolean(false);

    @Getter
    private volatile ImportStatus lastStatus = ImportStatus.idle();

    public boolean isImportInProgress() {
        return importInProgress.get();
    }

    public ImportStatus importDatasetSync() {
        if (dataStore.isLoaded()) {
            log.info("Dataset already loaded, skipping import");
            lastStatus = ImportStatus.alreadyLoaded(dataStore.getStats());
            return lastStatus;
        }
        return executeImportBlocking();
    }

    public ImportStatus triggerImportAsync() {
        if (dataStore.isLoaded()) {
            log.info("Dataset already loaded, skipping import");
            lastStatus = ImportStatus.alreadyLoaded(dataStore.getStats());
            return lastStatus;
        }
        if (!importInProgress.compareAndSet(false, true)) {
            throw new IllegalStateException("Import is already in progress");
        }

        lastStatus = ImportStatus.inProgress();
        importTaskExecutor.execute(this::runImportSafely);
        return lastStatus;
    }

    private ImportStatus executeImportBlocking() {
        if (!importInProgress.compareAndSet(false, true)) {
            throw new IllegalStateException("Import is already in progress");
        }
        return runImportSafely();
    }

    private ImportStatus runImportSafely() {
        long startedAt = System.currentTimeMillis();
        Timer.Sample sample = Timer.start(meterRegistry);
        try {
            log.info("Starting IMDb dataset import");
            ImdbDataStore.MutableBuilder builder = new ImdbDataStore.MutableBuilder();

            importTitles(builder);
            importPersons(builder);
            importCrews(builder);
            importRatings(builder);
            importPrincipals(builder);

            dataStore.replace(builder.build());
            lastStatus = ImportStatus.success(System.currentTimeMillis() - startedAt, dataStore.getStats());
            log.info("IMDb dataset import completed in {} ms", lastStatus.durationMs());
            return lastStatus;
        } catch (Exception ex) {
            lastStatus = ImportStatus.failure(ex.getMessage());
            log.error("IMDb dataset import failed", ex);
            if (Thread.currentThread().getName().startsWith("import-")) {
                return lastStatus;
            }
            throw new IllegalStateException("Failed to import IMDb dataset: " + ex.getMessage(), ex);
        } finally {
            sample.stop(Timer.builder("imdb.import.duration").register(meterRegistry));
            importInProgress.set(false);
        }
    }

    private void importTitles(ImdbDataStore.MutableBuilder builder) throws IOException {
        log.info("Importing title.basics");
        try (BufferedReader reader = openDataset("title.basics.tsv.gz")) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                Title title = Title.builder()
                        .tconst(fields[0])
                        .titleType(fields[1])
                        .primaryTitle(fields[2])
                        .originalTitle(fields[3])
                        .adult(TsvParser.parseBoolean(fields[4]))
                        .startYear(TsvParser.parseInteger(fields[5]))
                        .endYear(TsvParser.parseInteger(fields[6]))
                        .runtimeMinutes(TsvParser.parseInteger(fields[7]))
                        .genres(TsvParser.splitArray(fields[8]))
                        .build();
                builder.addTitle(title);
            }
        }
    }

    private void importPersons(ImdbDataStore.MutableBuilder builder) throws IOException {
        log.info("Importing name.basics");
        try (BufferedReader reader = openDataset("name.basics.tsv.gz")) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                Person person = Person.builder()
                        .nconst(fields[0])
                        .primaryName(fields[1])
                        .birthYear(TsvParser.parseInteger(fields[2]))
                        .deathYear(TsvParser.parseInteger(fields[3]))
                        .primaryProfession(TsvParser.splitArray(fields[4]))
                        .knownForTitles(TsvParser.splitArray(fields[5]))
                        .build();
                builder.addPerson(person);
            }
        }
    }

    private void importCrews(ImdbDataStore.MutableBuilder builder) throws IOException {
        log.info("Importing title.crew");
        try (BufferedReader reader = openDataset("title.crew.tsv.gz")) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                Crew crew = Crew.builder()
                        .tconst(fields[0])
                        .directors(TsvParser.splitArray(fields[1]))
                        .writers(TsvParser.splitArray(fields[2]))
                        .build();
                builder.addCrew(crew);
            }
        }
    }

    private void importRatings(ImdbDataStore.MutableBuilder builder) throws IOException {
        log.info("Importing title.ratings");
        try (BufferedReader reader = openDataset("title.ratings.tsv.gz")) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                Rating rating = Rating.builder()
                        .tconst(fields[0])
                        .averageRating(TsvParser.parseDouble(fields[1]))
                        .numVotes(TsvParser.parseInt(fields[2]))
                        .build();
                builder.addRating(rating);
            }
        }
    }

    private void importPrincipals(ImdbDataStore.MutableBuilder builder) throws IOException {
        log.info("Importing title.principals");
        try (BufferedReader reader = openDataset("title.principals.tsv.gz")) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] fields = line.split("\t", -1);
                Principal principal = Principal.builder()
                        .tconst(fields[0])
                        .ordering(TsvParser.parseInt(fields[1]))
                        .nconst(fields[2])
                        .category(fields[3])
                        .job(TsvParser.nullIfMissing(fields[4]))
                        .characters(TsvParser.nullIfMissing(fields[5]))
                        .build();
                builder.addPrincipal(principal);
            }
        }
    }

    private BufferedReader openDataset(String fileName) throws IOException {
        BufferedReader classpathReader = openClasspathDataset(fileName);
        if (classpathReader != null) {
            return classpathReader;
        }

        Path localPath = resolveLocalPath(fileName);
        if (Files.exists(localPath)) {
            log.info("Reading dataset file from local path: {}", localPath);
            return TsvParser.openTsv(localPath);
        }

        if (fileName.endsWith(".gz")) {
            Path uncompressedPath = resolveLocalPath(fileName.substring(0, fileName.length() - 3));
            if (Files.exists(uncompressedPath)) {
                log.info("Reading uncompressed dataset file from local path: {}", uncompressedPath);
                return TsvParser.openTsv(uncompressedPath);
            }
        }

        String url = properties.getDatasetBaseUrl().replaceAll("/$", "") + "/" + fileName;
        log.info("Downloading dataset file from {}", url);
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMinutes(30))
                    .GET()
                    .build();
            HttpResponse<InputStream> response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() != 200) {
                throw new IOException("Failed to download " + url + ", status=" + response.statusCode());
            }
            return TsvParser.openTsv(response.body(), fileName.endsWith(".gz"));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException("Download interrupted for " + url, ex);
        }
    }

    private BufferedReader openClasspathDataset(String fileName) throws IOException {
        ClassLoader classLoader = getClass().getClassLoader();
        InputStream stream = classLoader.getResourceAsStream("imdb/" + fileName);
        if (stream != null) {
            log.info("Reading dataset file from classpath: imdb/{}", fileName);
            return TsvParser.openTsv(stream, fileName.endsWith(".gz"));
        }

        if (fileName.endsWith(".gz")) {
            String uncompressedName = fileName.substring(0, fileName.length() - 3);
            stream = classLoader.getResourceAsStream("imdb/" + uncompressedName);
            if (stream != null) {
                log.info("Reading uncompressed dataset file from classpath: imdb/{}", uncompressedName);
                return TsvParser.openTsv(stream, false);
            }
        }

        return null;
    }

    private Path resolveLocalPath(String fileName) {
        String configuredPath = properties.getLocalDatasetPath();
        if (configuredPath == null || configuredPath.isBlank()) {
            return Path.of(fileName);
        }
        return Path.of(configuredPath, fileName);
    }

    public record ImportStatus(
            String state,
            String message,
            long durationMs,
            ImdbDataStore.ImportStats stats
    ) {
        static ImportStatus idle() {
            return new ImportStatus("IDLE", "No import has been executed yet", 0, null);
        }

        static ImportStatus inProgress() {
            return new ImportStatus("IN_PROGRESS", "Dataset import is currently running", 0, null);
        }

        static ImportStatus success(long durationMs, ImdbDataStore.ImportStats stats) {
            return new ImportStatus("SUCCESS", "Dataset imported successfully", durationMs, stats);
        }

        static ImportStatus failure(String message) {
            return new ImportStatus("FAILED", message, 0, null);
        }

        static ImportStatus alreadyLoaded(ImdbDataStore.ImportStats stats) {
            return new ImportStatus("ALREADY_LOADED", "Dataset is already loaded in memory", 0, stats);
        }
    }
}
