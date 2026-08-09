# FindMeJob

**Live demo: [findmejob-two.vercel.app](https://findmejob-two.vercel.app)**
(backend: [findmejob-backend.onrender.com](https://findmejob-backend.onrender.com) — free tier, may take ~30s to wake up on first request)

A Spring Boot backend that ingests job listings from an external API (Adzuna),
lets users set role/location/skill preferences, and ranks jobs against those
preferences with a pluggable scoring strategy.

## Why this project exists

Most of my portfolio work leans heavily on ML/data projects. This one is a
deliberate counterweight for SDE-1 interviews: it has no model training or
notebooks in it. It exists to demonstrate the things an SDE-1 interview
actually probes for on the backend track — relational schema design, layered
architecture (controller/service/repository), authentication done correctly,
interfaces used for real extensibility points (not decoration), and clean
API/DTO boundaries. Every non-obvious decision below is something I can
defend in an interview, not just something that "worked."

## Tech stack

- Java 21, Spring Boot 3.3.4
- Spring Web, Spring Data JPA, Spring Security, Bean Validation
- MySQL (via mysql-connector-j)
- JWT auth via jjwt 0.12.x (HS256)
- Apache PDFBox 3.x for resume text extraction
- Lombok

## Running locally

### Prerequisites
- Java 21 (or newer JDK; if annotation processing fails on a very new JDK,
  bump the `lombok.version` property in `pom.xml`)
- A running MySQL instance (the app auto-creates the `findmejob` schema)

### Environment variables

| Variable | Purpose | Default |
|---|---|---|
| `DB_USERNAME` | MySQL username | `root` |
| `DB_PASSWORD` | MySQL password | (empty) |
| `JWT_SECRET` | HS256 signing secret (use a long random value in prod) | dev fallback in `application.yml` |
| `ADZUNA_APP_ID` | Adzuna API app id | (empty) |
| `ADZUNA_APP_KEY` | Adzuna API app key | (empty) |

### Run

```bash
export DB_USERNAME=root
export DB_PASSWORD=yourpassword
export JWT_SECRET=$(openssl rand -base64 48)
export ADZUNA_APP_ID=your-app-id
export ADZUNA_APP_KEY=your-app-key

./mvnw spring-boot:run
```

The app starts on `http://localhost:8080`. Job ingestion runs on the cron
schedule in `ingestion.cron` (hourly by default) but you don't need
Adzuna credentials to register/login/set preferences — you only need them
for job data to actually populate.

## API endpoints

All endpoints are versioned under `/api/v1`.

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/v1/auth/register` | none | Create an account, returns a JWT |
| POST | `/api/v1/auth/login` | none | Authenticate, returns a JWT |
| PUT | `/api/v1/preferences` | JWT | Upsert role/location/experience/salary/skills |
| GET | `/api/v1/preferences` | JWT | Get current preferences |
| GET | `/api/v1/matches?page=&size=` | JWT | Ranked, paginated job matches |
| POST | `/api/v1/resume` | JWT | Upload a PDF resume, get suggested skills |

Auth: send `Authorization: Bearer <token>` on all endpoints except
`/api/v1/auth/**`.

## Database schema (brief)

- `users(id, email UNIQUE, password_hash, created_at)`
- `skills(id, name UNIQUE)`
- `user_skills(user_id, skill_id)` — normalized many-to-many join table
- `user_preferences(id, user_id FK UNIQUE, preferred_role, preferred_location, min_experience, salary_expectation)`
- `job_listings(id, external_job_id UNIQUE, title, company_name, location, category, job_type, description, posted_date, apply_url)` — indexed on `posted_date` and `category`
- `matches(id, user_id FK, job_id FK, match_score, match_status, matched_at)`

Hibernate generates this schema from the entity mappings (`ddl-auto: update`).

## Architecture decisions

**DTOs, never entities, on the wire.** Every controller returns/accepts a
record in `dto/`, never a JPA entity. This stops `password_hash` (or any
other internal column) from ever leaking into an API response, and it means
the DB schema can change without breaking the API contract, or vice versa.

**`JobProvider` interface for the external data source.** `AdzunaJobProvider`
is the only class that knows Adzuna's JSON shape. Ingestion and matching code
depend only on the `JobProvider` interface and `JobListingDto`, so adding a
second source (LinkedIn, Indeed, a scraper) means writing one new class, not
touching existing code — an interview-friendly example of the Open/Closed
principle and the Strategy pattern applied to I/O.

**`MatchingStrategy` interface, explicitly designed for an ML swap-in later.**
The current implementation (`KeywordMatchingStrategy`) is a simple,
explainable rule-based scorer (skill keyword hits, title/location matches).
It's intentionally not ML — but because scoring is behind an interface,
a future embedding-similarity or learned-ranking strategy can be dropped in
as a new `@Component` without changing `MatchService` or any controller.

**Scheduled batch ingestion, not synchronous fetch-on-request.**
`JobIngestionService` runs on a cron schedule and persists new listings.
Serving matches never makes an external HTTP call in the request path, so
read latency and availability aren't coupled to a third-party API's uptime
or rate limits.

**Normalized skills tables, not a CSV column.** Skills live in `skills` and
`user_skills` rather than a comma-separated string on `users`. This makes
skill lookups indexable/queryable (`findByNameIgnoreCase`), avoids parsing
strings at query time, and models the actual many-to-many relationship.

**Stateless JWT auth.** No server-side session store — `SecurityConfig` sets
`SessionCreationPolicy.STATELESS` and a custom `JwtAuthenticationFilter`
populates the security context per-request from the bearer token. This
scales horizontally without sticky sessions or a shared session cache.

**API versioning from day one.** Every route is under `/api/v1`, so breaking
changes later get a `/api/v2` instead of breaking existing clients.

**Indexes on `job_listings.posted_date` and `job_listings.category`.** These
are the two columns ingestion/matching filter and sort on most; the indexes
are declared explicitly via `@Table(indexes = ...)` rather than left implicit.

**Centralized, typed configuration.** All external config (Adzuna creds,
resume upload dir, skills dictionary, ingestion cron) is bound via
`@ConfigurationProperties` records (`AdzunaProperties`, `ResumeProperties`)
against `application.yml`, with env-var overrides — no scattered `@Value`
strings duplicating property paths.

**Enums for type safety.** `JobType` and `MatchStatus` are Java enums
(`FULL_TIME`, `PENDING`, etc.) rather than free-text strings, so invalid
states are caught at compile time / persistence time instead of silently
stored as typos.

## Known scope cuts

- Resume parsing is deliberately rule-based (substring keyword matching
  against a configurable skills dictionary), not NLP/ML-based extraction.
  That's called out in `ResumeService` as a clear future-improvement area,
  consistent with keeping ML out of this particular project's scope.
- `MatchService` recomputes match scores for a user against all listings on
  each `GET /matches` call rather than maintaining a separate background
  recomputation job — simple and correct for a portfolio-scale dataset, but
  the first thing to change if job volume grew large (e.g. move scoring to
  the ingestion path or a queue-driven worker).
