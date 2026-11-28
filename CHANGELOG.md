# Changelog

All notable changes to this project are documented here. This file follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and Semantic
Versioning.

## [Unreleased]

### Added

- Gradle multi-module scaffold with convention plugins and a version catalog.
- `core/run` state machine with an allowed-transition table and unit tests.
- `core/i18n` MiniMessage rendering, locale resolution and key-parity tests.
- `platform` scheduler abstraction, Paper implementation, and feature-based
  platform detection.
- `plugin` entry point with `/sdungeon` (`/sdng`) `help` and `version`.
- Architecture tests, CI build workflow, issue and pull request templates.
- `docs/adr/0001-module-structure.md` and
  `docs/adr/0002-version-floor.md`.
- Versioned dungeon definitions with relative spawn coordinates and
  machine-readable validation findings.
- `InstanceProvider`, `InstanceHandle`, `TeleportGateway` and a Paper
  `WorldCopyProvider` with asynchronous template copy, global-thread world
  load/unload and a startup sweep for leftover `sdng_` worlds.
- Fail-closed path safety, template copying and generated-instance cleanup,
  including symlink and traversal rejection.
- `/sdungeon admin validate [id|file|all]` and
  `/sdungeon admin test-instance [id]`, with localized operator messages and an
  op-only `exsuperiordungeons.admin` permission.
- Server-free contract tests for core file safety and the instance provider.
- Optional `party.min-size`/`party.max-size` and `run.lives`/
  `run.time-limit-seconds` fields in versioned dungeon files.
- `core/party` with six-character join codes, size limits, leader transfer and
  a ready gate with a configurable timeout and leader cancel.
- `core/run` lifecycle object with team lives, timer, reconnect grace and
  cleanup through the existing state machine.
- `/sdungeon open|join|leave|ready|start|exit` and `/sdungeon party info|cancel`
  with permission nodes and localized messages.
- Adventure boss bar showing the localized dungeon name and remaining time.
- Disconnect grace, death-based life loss, timeout failure, entity clearing and
  instance teardown on CLEANUP.

### Changed

- Version floor set to Paper 1.18.2 (from the provisional 1.17) because
  Paper 1.17.1 does not bundle MiniMessage.
- `/sdungeon help` now includes the admin subcommands and the M2 party/run
  commands.
- `OPEN -> CLEANUP` is now an allowed state transition so failed instance
  creation can still tear down.

### Fixed

- Test instances return the player to the previous location before teardown so
  an occupied world cannot block unload and leave a `sdng_` folder behind.
- Flatten dotted YAML catalog keys when loading bundled language files. The
  previous `getKeys(false)` loader stored only parent keys, so every dotted
  command message failed at runtime.
- Omit `uid.dat` and `session.lock` when copying a template world. Paper was
  rejecting generated instances as duplicate worlds before this fix.

### Not verified

- Paper 1.20.4 owner evidence covers dungeon validation, one generated world,
  the one-minute player return, unload halt and folder removal. CI smoke tests,
  startup sweep, disconnect/crash cleanup, permission denial, malformed dungeon
  output, Paper 1.18.2/26.3 and Folia remain unverified.
- M2 has build and server-free test evidence only. No running server, Paper
  instance, in-game command, boss bar render, reconnect, timeout or cleanup was
  exercised, and Folia remains unsupported at runtime.
- Runtime compatibility is still not claimed; see `docs/TESTING.md` and
  `docs/COMPATIBILITY.md`.
