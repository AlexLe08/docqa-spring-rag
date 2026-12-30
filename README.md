# docqa

DocQA: a document question-answering service in Java and Spring Boot. Upload documents, and it answers questions about them with an LLM, citing the passages it used (retrieval-augmented generation over Postgres and pgvector).

## Getting started

Java 25, which `.java-version` names: `mise install` with
[mise](https://mise.jdx.dev) (once per machine,
`mise settings add idiomatic_version_file_enable_tools java` lets it read
`.java-version`; it installs Temurin, as CI does), or your own way.
`./gradlew` downloads Gradle itself. Then:

```sh
# build, test, check
./gradlew build
# run it
./gradlew run
# what CI runs
scripts/check.sh
```

Settings come from environment variables, each listed in `.env.example`.
`cp .env.example .env` and fill in your own values; `.env` is gitignored.
`set -a && . ./.env && set +a` loads it into your shell before you run
the program.

In VS Code, F5 runs the program under the debugger, and the Testing view
runs or debugs a single test.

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

- [docs/roadmap.md](docs/roadmap.md): where the project stands and what's next
- [docs/decisions/](docs/decisions/): why things are the way they are
- [docs/github-setup.md](docs/github-setup.md): repository settings and rulesets
- [docs/releasing.md](docs/releasing.md): versions and releases, if it publishes any

## License

[MIT](LICENSE)
