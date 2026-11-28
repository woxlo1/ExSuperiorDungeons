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

### Changed

- Version floor set to Paper 1.18.2 (from the provisional 1.17) because
  Paper 1.17.1 does not bundle MiniMessage.
- `/sdungeon help` now includes the admin subcommands.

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
- Runtime compatibility is still not claimed; see `docs/TESTING.md` and
  `docs/COMPATIBILITY.md`.
