# Status

Where the work in progress stands, so the next agent can pick it up.
The agent that just worked replaces the fields below in every commit
(see "Handoff between agents" in `AGENTS.md`); Git keeps the history.

- Updated: 2026-12-30 by claude
- Issue: none
- Branch: claude/project-thread-vk785k (milestone 1.1, the skeleton)
- Done: milestone 1.1, the skeleton: repository set up for Java with
  Gradle; Spring Boot 4.2.1 app with /actuator/health; Postgres 16 +
  pgvector in compose.yaml; Flyway schema (users, documents, chunks,
  embeddings); Testcontainers tests; README, AGENTS.md, docs/plan.md,
  roadmap and decision record 0013 (Proposed, with a threat model; its
  Why waits on Alex); review fixes from PR #1's first review
- Next: PR review and Alex's merge; then 1.2, the core RAG loop
- Open questions: 0013's Why (Alex)
