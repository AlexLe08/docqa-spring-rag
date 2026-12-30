# docqa

DocQA: a document question-answering service in Java and Spring Boot. Upload documents, and it answers questions about them with an LLM, citing the passages it used (retrieval-augmented generation over Postgres and pgvector).

## Getting started

You need Java 25 and Docker:

- Java 25, which `.java-version` names: `mise install` with
  [mise](https://mise.jdx.dev) (once per machine,
  `mise settings add idiomatic_version_file_enable_tools java` lets it read
  `.java-version`; it installs Temurin, as CI does), or your own way.
  `./gradlew` downloads Gradle itself.
- Docker (Docker Desktop, Colima or OrbStack), running: Postgres runs in it
  locally, and the tests start their own Postgres in it through
  [Testcontainers](https://testcontainers.com).

Settings come from environment variables, each listed in `.env.example`.
`cp .env.example .env` and set your own `POSTGRES_PASSWORD`; `.env` is
gitignored. Docker Compose reads `.env` by itself.

```sh
# start Postgres 16 with pgvector (compose.yaml), on 127.0.0.1:5432
docker compose up -d
# run the service on http://localhost:8080; Flyway creates the tables
set -a && . ./.env && set +a
./gradlew bootRun
# in another terminal: "status":"UP" once the database is reachable
curl localhost:8080/actuator/health
# build, test (needs Docker running), check
./gradlew build
# what CI runs
scripts/check.sh
```

`docker compose down` stops Postgres and keeps its data;
`docker compose down -v` deletes the data too.

In VS Code, F5 runs the service under the debugger (reading `.env`), and
the Testing view runs or debugs a single test.

## What's in it

Milestone 1.1 of the [plan](docs/plan.md), the skeleton:

- A Spring Boot 4.2 service (`src/main/java/dev/alexle/docqa/`) that
  serves only `/actuator/health` so far.
- Postgres 16 with pgvector, the schema in Flyway migrations
  (`src/main/resources/db/migration/`): users, their documents, each
  document's chunks, and one embedding per chunk.
- Tests that run against a real Postgres, the same image as
  `compose.yaml`, through Testcontainers.

## Working on it

Each change is a small PR to `main`, squash-merged, with a
[Conventional Commits](https://www.conventionalcommits.org/) title
(`feat: …`, `fix: …`). `scripts/check.sh` runs everything CI runs.
`git config core.hooksPath .githooks` once per clone turns on the
pre-commit hook, which checks the staged files
(`scripts/setup-worktree.sh` does it for you).
[AGENTS.md](AGENTS.md) has the full workflow, for people and AI agents
alike.

A few more tools help, on top of the language's:

- [gh](https://cli.github.com), GitHub's command line
  (`brew install gh`, then `gh auth login`): opens PRs from the terminal,
  and lets `scripts/cleanup-merged.sh` tell when a branch was
  squash-merged
- [typos](https://github.com/crate-ci/typos) and
  [gitleaks](https://github.com/gitleaks/gitleaks)
  (`brew install typos-cli gitleaks`): the pre-commit hook and
  `scripts/check.sh` run them when they're installed; CI always does

## Docs

- [docs/plan.md](docs/plan.md): the project plan, milestone by milestone
- [docs/roadmap.md](docs/roadmap.md): where the project stands and what's next
- [docs/decisions/](docs/decisions/): why things are the way they are
- [docs/github-setup.md](docs/github-setup.md): repository settings and rulesets
- [docs/releasing.md](docs/releasing.md): versions and releases, if it publishes any

## License

[MIT](LICENSE)
