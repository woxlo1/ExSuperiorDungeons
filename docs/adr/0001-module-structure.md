# 0001. Module structure and dependency rules

- Status: Accepted
- Date: 2026-11-28
- Scope: v0.1.0 scaffold

## Context

ExSuperiorDungeons must be Folia-ready and multi-version-ready from the first
release, even though v0.1.0 only runs on Paper. Retrofitting scheduler and
instance abstractions later is expensive, and a single-module plugin cannot
enforce the boundary between pure logic and server APIs.

## Decision

Use a Gradle Kotlin DSL multi-module build with convention plugins in
`build-logic/` and a version catalog in `gradle/libs.versions.toml`.

Modules created for v0.1.0: `api`, `core`, `platform`, `platform-paper`,
`plugin`. `platform-folia`, `compat-*`, and `integration-*` are deliberately
not created yet; they arrive in v0.2.0 and later when the roadmap needs them.

Dependency direction:

```
plugin -> platform-paper, api, platform, core
platform-paper -> platform -> core
api -> Paper API only
core -> no Bukkit, Paper, NMS, or api module
```

Adventure and MiniMessage types are allowed in `core.i18n` only. All
Bukkit/Folia scheduler calls live in platform implementation modules. NMS is
allowed only in future `compat-*` modules.

ArchUnit (Apache-2.0, MIT-compatible) enforces these rules in `plugin`'s test
source set.

## Consequences

- `core` stays unit-testable without a server.
- Adding Folia later means adding `platform-folia`, not rewriting `core`.
- The plugin jar bundles only project modules; Paper supplies Adventure,
  MiniMessage, and the Paper API.
- Every new module must update the architecture tests in the same change.
