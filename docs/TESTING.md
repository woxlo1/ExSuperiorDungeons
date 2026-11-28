# Testing

## Automated

From the repository root:

```
./gradlew build
```

This compiles all modules with the Java 17 baseline, runs JUnit tests and the
ArchUnit module-boundary tests. No server is required.

Current automated coverage:

- `core/run`: every allowed and forbidden state transition, plus concurrent
  transition attempts.
- `core/i18n`: locale resolution, prefix behavior, placeholders, fail-closed
  missing keys.
- `platform/detect`: Paper detection when the Folia marker is absent.
- `plugin/i18n`: key parity between code, `en_US.yml` and `ja_JP.yml`.
- `plugin/arch`: module dependency rules.

## Manual checklist (not yet run)

Platform: Paper 1.20.4

- [ ] Fresh install: plugin enables with no warning or error in the log.
- [ ] `/sdungeon help` and `/sdng help` print the localized help line.
- [ ] `/sdungeon version` prints the jar version.
- [ ] An unknown subcommand prints the localized error line.
- [ ] Plugin disables cleanly with a clear message on a Folia server.

Platform: Paper 26.3

- [ ] Plugin loads with `api-version: 1.18` and `folia-supported: true` without
      descriptor warnings or errors.
- [ ] Chat output renders correctly with Adventure 5.2.0.

Later milestones add instance creation, crash cleanup, reload, and party
checks. This file must be extended when those features arrive.
