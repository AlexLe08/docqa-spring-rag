# Roadmap

Where the project stands and what comes next, against
[plan.md](plan.md). A feature's Done entry goes in its own PR, which also
moves or removes its Next up or Later item.

## Now

- Nothing yet.

## Next up

- 1.2 Core RAG loop: upload a PDF or Markdown file, chunk, embed, store;
  `/ask` retrieves the top-k chunks and answers with citations. Chooses
  the embedding model, which fixes the vector length and lets the HNSW
  index be added (see `V1__initial_schema.sql`).

## Later

- 1.3 `VectorStore` interface with a `PgVectorStore` implementation.
- 1.4 Async ingestion through a Postgres-backed job table.
- 1.5 JWT auth and per-user isolation, with a test that proves it.
- 1.6 Retries, timeouts, rate limiting and caching around the LLM calls.
- 1.7 Evaluation set and script.
- 1.8 React page in `web/`.
- 1.9 Deploy to AWS with Terraform in `infra/`.
- Stretch: VecDB (C++ vector engine) and its `VecDbStore` integration.

## Done

- Project created from the quick-start-repo template.
- 1.1 Skeleton: Spring Boot 4.2 service with `/actuator/health`,
  Postgres 16 + pgvector in `compose.yaml`, Flyway schema (users,
  documents, chunks, embeddings), Testcontainers tests, CI.
