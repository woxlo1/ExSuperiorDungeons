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

### Changed

- Version floor set to Paper 1.18.2 (from the provisional 1.17) because
  Paper 1.17.1 does not bundle MiniMessage.
