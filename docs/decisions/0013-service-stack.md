# 0013: DocQA's service stack: Spring Boot, Postgres with pgvector, Flyway

Status: Proposed · 2026-12-30

## Context

Milestone 1.1 of [the plan](../plan.md) is the service's skeleton. The
plan names its stack: Java 25, Spring Boot 4.1, Gradle with the Kotlin
DSL, PostgreSQL 16 with pgvector in Docker Compose, Flyway migrations
and Testcontainers. The repository came from the quick-start-repo
template, whose Java setup (Gradle, JUnit 6, Spotless, JaCoCo, CI
running `./gradlew build`) the service builds on.

On 2026-12-30, when the skeleton was written, Maven Central's newest
Spring Boot was 4.2.1 (4.2.0 came out in November 2026); 4.1's newest
was 4.1.4. The `pgvector/pgvector:pg16` image ran pgvector 1.0.0. AWS's
RDS for PostgreSQL has offered pgvector 0.8.0 since 16.5; the plan's
deploy (1.9) targets RDS.

Two of the plan's details differ from the template, and the skeleton
follows the template: decision records live in `docs/decisions/`, not
`docs/adr/`, and the Compose file is `compose.yaml`, not
`docker-compose.yml` (`AGENTS.md`, Hard constraints).

## Decision

The service is a Spring Boot 4.2 application built by Gradle, with
Spring Boot's BOM setting library versions. Its data lives in
PostgreSQL 16 with the pgvector extension, the schema changes only
through Flyway migrations, and tests run against the same Postgres image
through Testcontainers rather than an in-memory database. Locally,
Postgres runs from `compose.yaml`. The health check is Spring Boot
Actuator's `/actuator/health`, the only endpoint it serves for now.

**Why:** TODO(Alex)

## Threat model

This change brings in one secret, the database password, and the
endpoint that will be public once deployed (1.9); nothing is reachable
from the internet yet. Assets: the Postgres data (users' documents and
chunks, once 1.2 stores them) and its password. Actors: anyone on the
local network, anyone reading the public repository, and, from 1.9,
anyone on the internet. Standard tools carry it: Docker's port binding,
Spring Boot Actuator's exposure settings and Git's ignore rules; nothing
is custom.

| Threat | Mitigation | Residual risk |
| ------ | ---------- | ------------- |
| The database password committed to the public repository | It lives only in `.env`, which is gitignored and which agents may not read (`.claude/settings.json`); `.env.example` holds a placeholder; gitleaks runs in CI and the pre-commit hook | A real password pasted into `.env.example`; gitleaks catches common shapes, not every string |
| Someone on the local network reaching Postgres | `compose.yaml` binds the port to 127.0.0.1 only | Anyone with a shell on the machine itself |
| Postgres started with no password, or the app falling back to one | Compose refuses to start without `POSTGRES_PASSWORD` (`:?`); `application.yaml` has no default, so the app can't connect without it | None beyond the above |
| The health endpoint telling an outsider about the system | Only `health` is exposed over HTTP, with `show-details: never`, so it answers UP or DOWN and nothing else; tests check that `env` and `beans` are 404 and that no details show | It still says whether the database is up; auth, rate limits and Secrets Manager come with 1.5, 1.6 and 1.9, which revisit this |

## Consequences

- One database holds users, documents, chunks and vectors, so a query can
  filter by user and rank by distance in one statement, and per-user
  isolation (1.5) is a `where` clause rather than a second system.
- Spring Boot 4.2 rather than the plan's 4.1: newer, and supported
  longer; Spring Boot's own guides and most answers online still show
  4.0 and 4.1 code, and a few starters were renamed in 4.x (for example
  `spring-boot-starter-webmvc`).
- The tests need Docker running, locally and in CI (GitHub's
  `ubuntu-latest` runners have it). They take about 20 seconds more for
  the container, and the Spring context and its container are shared
  across test classes only while their configuration matches.
- The `embeddings.embedding` column has no fixed length yet, so it can't
  have a vector index; until 1.2 picks the embedding model and adds the
  HNSW index, a search scans every row. A model change later means
  re-embedding every chunk.
- The local image's pgvector (1.0.0) is newer than RDS's (0.8.0 on 16.5
  and later), so a feature that only 0.9 or 1.0 has would work locally
  and fail on AWS.
- `/actuator/health` reports only UP or DOWN, with no details, because it
  will face the internet once deployed; diagnosing a DOWN means reading
  the logs.
- Coverage counts nothing yet: the only main class, the entry point, is
  left out, so the JaCoCo minimum starts to bite with 1.2's code.
- Limits: one Postgres instance, scaled by a bigger instance or read
  replicas; pgvector's HNSW index suits up to a few million vectors on
  one node, which is far beyond a portfolio's documents.
- Revisit when: the service is first reachable from the internet
  (1.9), or a second secret arrives (the LLM API key, 1.2); Spring Boot
  4.2 nears the end of its open-source support, or 4.3 ships and Dependabot proposes it; the RDS deploy (1.9) is
  planned, to pin pgvector features to what RDS runs; vectors pass a few
  million, or VecDB (Phase 3) replaces pgvector for search.
