# Plan

The plan for DocQA, from Alex's project plan (December 2026), kept here
so every session can read it. Where the project stands against it is in
[roadmap.md](roadmap.md); a decision that changes the plan gets a record
in [decisions/](decisions/) and an edit here in the same PR.

## Overview

A document question-answering service in Java: users upload documents,
the service chunks and embeds them, and answers questions with an LLM,
citing the source passages. It starts on Postgres + pgvector, ships with
a small React page, and runs on AWS at a live URL.

Phase 1 is the whole project: it ends with a live URL, a working page,
evaluation numbers and tests in CI. VecDB, a C++ vector search engine
that can replace pgvector behind the `VectorStore` interface, is an
optional stretch (Phases 2 and 3), in its own repository, started only
once DocQA is live.

## Architecture

DocQA owns documents, users and the LLM calls; retrieval sits behind one
`VectorStore` interface, so another engine can replace pgvector without
touching the rest of the app. Postgres stores documents, chunk text and
job state. Both the REST API and the ingestion worker call the external
LLM and embedding APIs: hosted APIs on AWS, Ollama in local development.
Locally, everything runs in Docker Compose.

## Phase 1: the Java RAG service

**Stack:** Java 25 (LTS, Temurin via mise), Spring Boot, Gradle with the
Kotlin DSL (wrapper), Spring AI (or direct HTTP clients for the LLM and
embedding APIs), Ollama for local models during development, PostgreSQL
16 with pgvector, Flyway migrations, Testcontainers, Docker Compose.

**Web UI:** React with TypeScript on Vite, TanStack Query for status
polling, Tailwind for styling, Vitest and Playwright for tests.

**AWS:** ECR for images, ECS Express Mode (Fargate tasks behind an
Application Load Balancer) for the API and worker, RDS for PostgreSQL
with pgvector, S3 and CloudFront for the web page, Secrets Manager for
keys and the database password, Terraform for the infrastructure, and
GitHub Actions signing in to AWS with OIDC.

1. **1.1 Skeleton.** Spring Boot app, Postgres + pgvector in Docker
   Compose, Flyway schema for users, documents, chunks and embeddings.
   Health endpoint and CI running on every push.
2. **1.2 Core RAG loop.** Upload a PDF or Markdown file, extract text,
   chunk it (start with ~500-token chunks, ~50-token overlap), embed,
   store. An `/ask` endpoint embeds the question, retrieves the top-k
   chunks, and sends them to the LLM with a prompt that requires
   citations.
3. **1.3 VectorStore interface.** Put retrieval behind a `VectorStore`
   interface with a `PgVectorStore` implementation.
4. **1.4 Async ingestion.** Move chunking and embedding to a background
   worker fed by a queue (start with a Postgres-backed job table;
   RabbitMQ is an optional upgrade). Documents get a status: queued,
   processing, ready, failed.
5. **1.5 Auth and isolation.** JWT auth via Spring Security. Every query
   is scoped to the user's own documents, with a test that proves one
   user cannot retrieve another's chunks.
6. **1.6 Resilience.** Retries with backoff and timeouts around the LLM
   and embedding calls (Resilience4j), per-user rate limiting, and
   caching of repeated questions.
7. **1.7 Evaluation.** A small question set with expected source
   passages. A script reports retrieval hit rate and answer citation
   accuracy, so changes are measured rather than guessed.
8. **1.8 Web UI.** A small React page in `web/`: upload a file, a
   document list showing each status, and an ask box that shows the
   answer with its cited passages. Sign-in uses the JWT flow from 1.5. A
   Playwright test covers upload to cited answer.
9. **1.9 Deploy to AWS.** Terraform in `infra/` creates an ECR
   repository, the API and worker on ECS Express Mode with its
   AWS-provided HTTPS URL, RDS for PostgreSQL 16.5 or later (the first
   16.x release with pgvector 0.8.0 on RDS), the page on S3 behind
   CloudFront, and secrets in Secrets Manager. A GitHub Actions workflow
   builds the image, pushes it to ECR and deploys on every merge to
   `main`. A decision record covers the hosting choice.

Deploy comes last on purpose: by 1.9 the public URL already has auth and
rate limits in front of a paid LLM API.

**Out of scope for Phase 1:** design system work or a UI beyond those
screens, multi-tenant orgs, Kubernetes, and fine-tuning.

## Phases 2 and 3 (stretch)

- **VecDB:** an HNSW approximate nearest-neighbor index in C++20, with
  persistence and a gRPC API, benchmarked for recall and latency against
  a brute-force baseline. Its own repository.
- **Integration:** a `VecDbStore` implementation of `VectorStore`,
  switchable by config (`vectorstore.backend=pgvector|vecdb`); Postgres
  keeps the documents and chunk text, VecDB only the vectors, keyed by
  chunk id. The Phase 1 evaluation set and a load test then compare the
  two backends.

## Quality bar

A milestone is done only when its tests pass in CI and its README
section is updated, and from 1.9 on, when it is deployed.

| Area | DocQA (Java) | Web UI (TypeScript) |
| --- | --- | --- |
| Unit tests | JUnit + Mockito | Vitest + React Testing Library |
| Integration tests | Testcontainers (real Postgres) | Playwright: upload to cited answer |
| Static checks | Spotless, Checkstyle or Error Prone | ESLint, Prettier, strict `tsc` |
| Safety checks | Dependency scanning (Dependabot) | Dependency scanning (Dependabot) |
| Performance | k6 load test on `/ask` | Lighthouse run on the deployed page |
| Observability | Structured JSON logs, Micrometer metrics, request ids, CloudWatch on AWS | Request id shown with errors |
| CI | GitHub Actions: build, test, Docker image, push to ECR, deploy | GitHub Actions: build, test, deploy to S3 |
| Infrastructure | Terraform; `terraform plan` on every pull request | Terraform (same stack) |

Decisions such as chunk size, the hosting choice and the consistency
approach get decision records in [decisions/](decisions/).

## Repository layout

```
src/main/java/...            the service
src/main/resources/db/migration/   Flyway migrations
src/test/java/...            tests
web/                         the React page (1.8)
infra/                       Terraform (1.9)
eval/                        evaluation set and script (1.7)
docs/decisions/              decision records
compose.yaml                 local services
```

`web/` and `infra/` live in this repository so one pull request can
change the API, the page and the deploy together. Each folder is added
by the milestone that needs it.
