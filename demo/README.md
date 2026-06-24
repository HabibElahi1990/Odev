# IMDb REST API

A standalone Spring Boot application built as a technical assignment. It imports the [IMDb non-commercial datasets](https://www.imdb.com/interfaces/) and exposes RESTful HTTP APIs to query movies and TV titles, actors, directors, and genres.

The focus of this project is **performance** (streaming import, in-memory indexes) and **clean code** (layered architecture, small focused classes, test coverage).

---

## What This Project Does

The application solves five requirements from the assignment:

| # | Requirement | API |
|---|-------------|-----|
| 1 | Import the IMDb dataset into the application | `POST /api/import` |
| 2 | Return titles where the **same person** is both director and writer **and is still alive** | `GET /api/titles/director-writer-alive` |
| 3 | Given two actors, return all titles where **both** appeared | `GET /api/titles/shared-actors?actor1={nconst}&actor2={nconst}` |
| 4 | Given a genre, return the **best title per year** (by rating, then vote count) | `GET /api/titles/best-by-genre?genre={genre}` |
| 5 | Count HTTP requests received since the last startup | `GET /api/stats/requests` |

There is **no UI**. All functionality is exposed through JSON REST endpoints.

---

## Tech Stack

| Layer | Choice | Why |
|-------|--------|-----|
| Language | Java 21 (Java 8+ style) | Required by assignment |
| Framework | Spring Boot 4 + Web MVC | Mature REST support, DI, validation, testing |
| Storage | In-memory maps + indexes | No external DB; runs standalone |
| Import | Streaming TSV/GZIP parser | Handles large files without loading everything at once |

Spring Boot was chosen because it provides production-ready HTTP APIs, configuration, exception handling, and testing utilities with minimal boilerplate.

---

## How It Is Implemented

### High-level architecture

```
HTTP Request
     │
     ▼
Controller  (REST endpoints, validation)
     │
     ▼
Service     (business logic, query algorithms)
     │
     ▼
ImdbDataStore (in-memory snapshot + indexes)
     ▲
     │
ImdbImportService (streaming TSV/GZIP import)
```

### Package structure

```
com.example.demo
├── controller/     REST API endpoints
├── service/        Query logic and request counter
├── repository/     ImdbDataStore (thread-safe in-memory data)
├── importing/      TSV parser and dataset import
├── domain/         Title, Person, Crew, Rating, Principal
├── dto/            JSON response objects
├── config/         Spring configuration, properties, interceptor
└── exception/      Global error handling (RFC 7807 Problem Details)
```

### Dataset import

On `POST /api/import`, the application reads five IMDb files:

| File | Content |
|------|---------|
| `title.basics.tsv.gz` | Titles, years, genres |
| `name.basics.tsv.gz` | People, birth/death years |
| `title.crew.tsv.gz` | Directors and writers per title |
| `title.ratings.tsv.gz` | Average rating and vote count |
| `title.principals.tsv.gz` | Cast (actors/actresses) per title |

**Import resolution order** (first match wins):

1. **Classpath** — `src/main/resources/imdb/` (bundled with the app)
2. **Local folder** — path configured in `imdb.local-dataset-path`
3. **Remote download** — from `https://datasets.imdbws.com`

Files are parsed line-by-line (streaming). After import completes, a new immutable snapshot replaces the old one in `ImdbDataStore`. During snapshot creation, query indexes are built once:

- **Director-writer-alive list** — pre-filtered and sorted
- **Best title per genre/year** — inverted index keyed by normalized genre
- **Person name index** — exact and prefix lookup for actor search

Manual import via `POST /api/import` runs **asynchronously** (`202 Accepted`) and can be tracked with `GET /api/import/status`. Startup import remains synchronous so the API is ready once the app finishes booting.

### Query logic

**Director + writer + alive**

- Uses a pre-built index created during import
- Each entry links a title to a living person who is both director and writer

**Shared actors**

- Uses a pre-built inverted index: `actor nconst → Set<title tconst>`
- Intersect the two actor sets and return matching titles
- Accepts either `nconst` (`nm0000002`) or an exact actor name (`Al Pacino`)

**Best by genre per year**

- Uses a pre-built genre/year index created during import
- For each year keep the title with the highest `averageRating`, breaking ties by `numVotes`

**Actor name search**

- `GET /api/people/search?name=` resolves names via an in-memory name index

**Request counter**

- A Spring MVC interceptor (`RequestCountingInterceptor`) increments an `AtomicLong` on every `/api/**` request
- Counter resets on application restart

**Pagination**

- Title query endpoints accept optional `page` (default `0`) and `size` (default `20`, max `100`)
- Responses use a `PageResponse` wrapper with `content`, `totalElements`, and `totalPages`

### Performance decisions

- **No external database** — all queries hit in-memory structures
- **Single-pass streaming import** — no intermediate storage
- **Immutable snapshot swap** — safe concurrent reads after import
- **Pre-computed query indexes** — director-writer-alive, genre/year bests, and person names
- **Actor inverted index** — O(1) lookup for shared-actor queries instead of scanning all principals
- **Micrometer metrics** — query timers (`imdb.query`) and import duration (`imdb.import.duration`)

---

## Dataset Files

The five main IMDb files belong in:

```
src/main/resources/imdb/
├── title.basics.tsv.gz
├── name.basics.tsv.gz
├── title.crew.tsv.gz
├── title.ratings.tsv.gz
└── title.principals.tsv.gz
```

These files total roughly **1.5–2 GB**. They are excluded from Git (see `.gitignore`).

### Download datasets

**Windows (PowerShell):**

```powershell
.\scripts\download-imdb-datasets.ps1
```

**Manual download** from https://datasets.imdbws.com/ into `src/main/resources/imdb/`.

If no local files are found, the app downloads them automatically on `POST /api/import`.

---

## Requirements

- JDK 21+
- Maven 3.9+ (wrapper included)

---

## Run the Application

```bash
./mvnw spring-boot:run
```

Import the dataset manually (async):

```bash
curl -X POST http://localhost:8080/api/import
curl http://localhost:8080/api/import/status
```

```bash
curl http://localhost:8080/api/import/stats
```

### Docker

Build the JAR first, then start the container:

```bash
./mvnw -DskipTests package
docker compose up --build
```

Mount your dataset files into `./datasets/imdb/` before starting. The container reads them from `/data/imdb`.

### Swagger UI

Interactive API docs are available at:

```
http://localhost:8080/swagger-ui.html
```

OpenAPI JSON:

```
http://localhost:8080/api-docs
```

### Metrics

```bash
curl http://localhost:8080/actuator/metrics/imdb.query
curl http://localhost:8080/actuator/prometheus
```

### Auto-import on startup

```yaml
# application.yaml
imdb:
  import-on-startup: true
```

> **Note:** Importing the full dataset requires several GB of RAM. For development, use the sample data under `src/test/resources/sample-data/`.

### Use an external folder instead of classpath

```yaml
imdb:
  local-dataset-path: D:/datasets/imdb
  import-on-startup: true
```

---

## API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/import` | Start async dataset import (`202`) or return `ALREADY_LOADED` |
| `GET` | `/api/import/status` | Last import result / in-progress state |
| `GET` | `/api/import/stats` | Loaded record counts |
| `GET` | `/api/titles/director-writer-alive?page=&size=` | Living director-writer titles (paginated) |
| `GET` | `/api/titles/shared-actors?actor1=&actor2=&page=&size=` | Titles shared by two actors (paginated) |
| `GET` | `/api/titles/best-by-genre?genre=&page=&size=` | Best title per year for a genre (paginated) |
| `GET` | `/api/people/search?name=&limit=` | Search people/actors by name |
| `GET` | `/api/stats/requests` | HTTP request count since startup |

### Examples

```bash
curl "http://localhost:8080/api/titles/director-writer-alive?page=0&size=20"
curl "http://localhost:8080/api/titles/shared-actors?actor1=Al%20Pacino&actor2=Robert%20De%20Niro"
curl "http://localhost:8080/api/titles/best-by-genre?genre=Comedy"
curl "http://localhost:8080/api/people/search?name=Leonardo"
curl "http://localhost:8080/api/stats/requests"
```

Actor and person IDs use IMDb `nconst` format (e.g. `nm0000138`). Title IDs use `tconst` format (e.g. `tt0111161`).

### Error responses

Errors are returned as [RFC 7807 Problem Details](https://datatracker.ietf.org/doc/html/rfc7807) JSON:

| Status | When |
|--------|------|
| `400` | Invalid or missing parameters |
| `409` | Import already in progress |
| `503` | Dataset not loaded yet |

---

## Tests

```bash
./mvnw test
```

Tests use a small sample dataset in `src/test/resources/sample-data/` (9 titles, 8 people). No full IMDb download is needed to run tests.

---

## Future Improvements (Given More Time)

1. **Fuzzy name search** — tolerate typos when resolving actor names.
2. **Streaming/paged import progress** — expose percent-complete during long imports.
3. **Kubernetes manifests** — health probes and horizontal scaling guidance for large in-memory datasets.
4. **Result caching** — optional TTL cache for repeated identical queries.
5. **Integration tests against a trimmed public dataset slice** — without requiring the full 2 GB download in CI.

---

## License & Data

This project uses IMDb non-commercial datasets. See [IMDb interfaces and terms](https://www.imdb.com/interfaces/).
