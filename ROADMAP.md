# ROADMAP.md

Release plan for **ExSuperiorDungeons**. Each version has a clear scope. Do not pull work from a later
version into an earlier one without the owner's approval.

Dates are intentionally omitted. The plan is sequential: finish a version, release it, then start the next.

**No artificial limits:** all features are available to everyone. The plugin never ships a restricted
free tier (for example caps on stages, missions, or concurrent instances); see `AGENTS.md` golden rule 11.

**Strategy:** v0.1.0 ships on Paper only, but its architecture is already **Folia-ready and
multi-version-ready** (modules, scheduler abstraction, `InstanceHandle`, relative coordinates).
v0.2.0 then adds Folia and the multi-version layer without reworking the core.

---

## v0.1.0 - Foundations (first public beta, Paper only)

**Goal:** a party can enter a private dungeon instance, clear stages, fight a boss, get rewards,
and leave. The server stays clean afterwards, even after a crash. The code base is structured so that
Folia and multiple Minecraft versions can be added later **without changing `core` or file formats**.

**In scope**

- Project setup: Gradle (Kotlin DSL) **multi-module** build with `build-logic` convention plugins,
  MIT license, README, CI build, issue and PR templates.
  Modules created now: `api`, `core`, `platform`, `platform-paper`, `plugin`.
- **Architecture enforcement:** architecture tests for the module rules in `AGENTS.md` section 5
  (no Bukkit in `core`, no scheduler calls outside `platform-*`, no NMS outside `compat-*`).
- **Platform abstraction:**
  - `Scheduler` with four contexts (global, region/location, entity, async); Paper implementation.
  - `InstanceProvider` returning an `InstanceHandle` (world, origin, bounds); `WorldCopyProvider`
    as the Paper implementation (no Multiverse dependency).
  - Platform detection: on Folia the plugin refuses to enable with a clear message (fail closed).
- Descriptor: `plugin.yml` already contains `folia-supported: true` (set once, never changed later).
  Because of this flag Folia loads the plugin, and the platform guard above is what keeps it disabled
  until v0.2.0.
- **Relative coordinates:** all coordinates in dungeon files are relative to the instance origin.
- **Thread-safe run model:** run state and shared lives/timer are safe under concurrent access.
- No use of the Bukkit scoreboard API (boss bars/titles only).
- Internationalization: MiniMessage language files, locale resolution, `en_US` and `ja_JP`,
  key-parity unit test, `docs/I18N.md`.
- Dungeon definitions loaded from `dungeons/<id>.yml` with `schema-version`.
- `/sdungeon admin validate <id|all>`: actionable validation errors.
- Instance lifecycle on Paper: asynchronous template copy, world creation, teardown, and
  **startup sweep** of leftover `sdng_` worlds.
- Parties: create, join with a short code, leave, leader starts the run, min/max party size,
  and a **ready check** (all members confirm before the run starts; configurable timeout).
- Run state machine: `OPEN -> STARTING -> RUNNING -> COMPLETED | FAILED -> CLEANUP -> CLOSED`.
- Stages and objectives: `kill-all` and `kill-boss` (vanilla mobs only).
- Shared team lives, time limit, boss bar.
- Rewards: per-player commands and items on completion; cooldown per player and dungeon.
- Run hooks: configurable commands on **start, completion, and failure** (same safe placeholder rules as rewards).
- Hot reload: `/sdungeon admin reload` reloads config, language files, and dungeon definitions without a
  restart; runs already in progress keep the definition they started with.
- Basic exploit guards: configurable blocked commands, ender pearl and chorus fruit teleport blocking inside instances.
- Disconnect handling: reconnect within a grace period, otherwise treated as left.
- One example dungeon (small template world) and a getting-started guide.
- Manual test checklist in `docs/TESTING.md`; initial `docs/COMPATIBILITY.md`; first ADRs in `docs/adr/`.

**Out of scope:** Folia support itself, `compat-*` modules, in-game editor, GUI, MythicMobs integration,
difficulty, leaderboards, PlaceholderAPI.

**Exit criteria**

- A full run works with 1 player and with a full party on a clean Paper server (the supported version).
- Killing the server mid-run and restarting leaves no `sdng_` worlds behind.
- A new user can install the plugin and run the example dungeon using only the README.
- CI is green; unit tests cover the state machine, validation, join codes, cooldowns, i18n parity, and
  path safety; architecture tests pass.
- Starting the plugin on Folia produces a clear "not supported yet" message and no partial startup.

---

## v0.2.0 - Platform expansion (Folia and multiple Minecraft versions)

**Goal:** the same jar runs on Folia and on the whole declared Minecraft version range, with
verified behavior and a published compatibility matrix.

**In scope**

- **Design spike first (ADR):** decide how templates are pasted into a shared world without creating
  worlds (for example reading template region data directly, vanilla structure NBT, or an optional
  WorldEdit/FAWE adapter), including performance and chunk-loading behavior on Folia. No implementation
  starts before the ADR is accepted by the owner.
- `platform-folia` module:
  - Folia `Scheduler` implementation (global, region, entity, async schedulers).
  - `GridPasteProvider`: slot allocator with safety margins, persisted slot registry, async-safe paste,
    bounds-limited clearing, startup sweep (`AGENTS.md` section 8.2).
  - Folia-safe teleports, boss bars, mob spawning, kill detection, and reward delivery.
- **Thread-safety audit** of every listener, task, and shared structure in the code base, with findings
  fixed or documented.
- **Compat layer:** `platform/detect` version detection, `ServiceLoader`-based selection, first
  `compat/v*` modules only where the public API is insufficient. Fail-closed behavior for unmatched versions.
- Supported range defined in `gradle.properties`; the build compiles against the oldest supported API.
- Remove the Folia startup guard once the exit criteria are met (`folia-supported: true` is already
  set since v0.1.0).
- CI: `smoke.yml` with a (version x platform) matrix; the contract test suite runs against both providers.
- `docs/COMPATIBILITY.md` filled in (tiers: Supported / Best-effort / Unsupported); `docs/TESTING.md`
  checklist split per platform; README updated with install notes per platform.

**Out of scope:** new gameplay features; third-party integrations (they follow in v0.3.0).

**Exit criteria**

- A full run works with 1 player and with a full party on **Paper and on Folia** for every version
  marked `Supported`.
- Killing the server mid-run on Folia and restarting leaves no stale slot content and an empty registry.
- Several concurrent instances on Folia (at least 3, placed in different regions) run without errors in the log.
- Starting the plugin on an unmatched version fails closed with an actionable message.
- CI smoke matrix is green; architecture and contract tests pass.

---

## v0.3.0 - Authoring and integrations

**Goal:** make it practical to build your own dungeons without hand-editing coordinates.

- In-game template edit mode: `/sdungeon admin edit <id>`; commands to set spawn, mob points, gates,
  and the boss arena; saves to the dungeon file (relative coordinates). The edit-mode design must work
  on both platforms and is decided in an ADR first (on Folia it may operate on a pasted copy).
- Guided setup checklist (`/sdungeon admin setup <id>`) that shows what is still missing.
- `MobProvider` interface; optional soft integration with **MythicMobs** (custom mobs and bosses) in
  `integration/mythicmobs`. Verify its Folia behavior before marking it supported on Folia.
- More objectives: `reach-location`, `survive-timer`, `key-door` (collect a key to open a gate),
  `switch` (activate switches to progress), and `defend` (protect a target for a duration).
- Loot tables: per-player rolls with weights/chances, configurable per dungeon and per boss.
- Entrances: enter a dungeon through a configured portal region or block trigger, with a waiting queue
  when no instance is free (no hard-coded instance cap; see `AGENTS.md` golden rule 11).
- Personal reward GUI (each player claims their own rewards; auto-claim when disconnected or inventory is full).
- PlaceholderAPI expansion (soft dependency, `integration/placeholderapi`).
- Spectator mode for eliminated players, and **revive** (teammates can revive an eliminated player,
  cost and cooldown configurable).
- Configuration migration framework for `config-version` and `schema-version` changes.

---

## v0.4.0 - Difficulty and progression

- Difficulty tiers per dungeon (for example `normal`, `hard`) with mob health and damage multipliers.
- Party-size scaling.
- Completion ratings (S/A/B) based on time and deaths.
- Statistics and leaderboards stored in SQLite (async access).
- `ItemProvider` interface with soft integrations: ItemsAdder, Nexo, CraftEngine (`integration/custom-items`).
- Instance pre-warming (pool of ready instances) to shorten start time, for both providers.
- Additional community language files accepted (documented process).

---

## v0.5.0 - Sharing and tooling

- **Dungeon pack format:** export and import a dungeon (definition and template) as a single zip
  (`/sdungeon admin pack export|import`). Includes metadata (name, author, version, required plugins,
  supported platforms/versions).
- Basic in-game GUI editor for common dungeon settings.
- Public API stabilization pass: documented events and API entry points.
- English and Japanese documentation site or `docs/` guide.
- Performance review (many concurrent instances on Paper and on Folia) and a published benchmark note.

---

## v0.6.0 - Longer content

- Tower dungeons (chained dungeons with shared party and lives).
- Entry costs (Vault, items) and weekly lockouts (`integration/vault`).
- Configurable result screen and run history command.
- More objectives driven by community feedback.

---

## v1.0.0 - Stable

- Public API frozen under SemVer.
- Config and dungeon schemas versioned with tested migrations.
- Complete documentation (install, build a dungeon, API, i18n, troubleshooting, compatibility).
- At least two minor releases without critical (data loss or instance leak) bugs.
- Unit tests cover all core logic; manual test checklist passes on the latest supported version of
  **each supported platform**.

## After v1.0 (ideas, not commitments)

- Geyser/Bedrock-friendly menus.
- Web-based dungeon editor.
- Optional procedural room assembly.
- Additional platform adapters if the Paper ecosystem introduces new server forks with different threading models.

---

## Versioning policy

- Semantic Versioning: `MAJOR.MINOR.PATCH`.
- Before 1.0: breaking changes are allowed in minor versions but must be listed under
  **Breaking changes** in `CHANGELOG.md`, with migration notes.
- Patch releases (`v0.1.1`) contain bug fixes, documentation, and compatibility updates only.
- Pre-releases use suffixes: `v0.2.0-beta.1`, `v0.2.0-rc.1`.

## Compatibility policy

- The supported Minecraft version range is declared in `gradle.properties` and mirrored in
  `docs/COMPATIBILITY.md`. A version/platform pair is **Supported** only if the CI smoke test is green and the
  manual checklist has been run on it.
- Range policy (owner's decision): support **as many Minecraft versions as technically feasible**, from the
  latest stable Paper release back to a floor justified in an ADR (API availability, Java baseline,
  CI feasibility; see `AGENTS.md` section 3). Versions are rolled out in tiers: newest first, older versions
  only after their smoke tests pass. Moving the floor requires an ADR; dropping an old version is a
  documented breaking change.
- When a new Minecraft version is released, publish a compatibility update as a patch release as soon as it
  is verified. Until then the new version stays `Best-effort` or `Unsupported` and fails closed if the
  compat layer does not match.
- Folia is `Supported` only from v0.2.0 and only for the versions listed in the matrix.
- Each release states the supported (version x platform) matrix and the required Java version in the
  changelog and on the download pages.

## Changelog

- File: `CHANGELOG.md`, "Keep a Changelog" format.
- Sections per release: `Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, `Security`, and `Breaking changes` (pre-1.0).
- Keep an `## [Unreleased]` section updated in every pull request.

## Release checklist

Performed by the owner. The agent may prepare the file changes for items 2 and 3, but never commits, tags, or publishes.

1. Confirm every item in the version's scope is merged, or explicitly moved to a later version.
2. Update `CHANGELOG.md`: move `Unreleased` entries under the new version heading with the date.
3. Bump the version in `gradle.properties`. Confirm `api-version`, the supported range, and the Java requirement are correct.
4. Ensure CI (build and, from v0.2.0, the smoke matrix) is green on `main`.
5. Update `docs/COMPATIBILITY.md` so it matches what will be announced.
6. Run the manual test checklist (`docs/TESTING.md`) on a clean server for **each platform and the newest
   and oldest supported version**: fresh install, run the example dungeon, crash-and-restart cleanup test,
   reload test.
7. Commit: `chore(release): vX.Y.Z`.
8. Create an annotated tag: `git tag -a vX.Y.Z -m "vX.Y.Z"` and push the tag.
9. Create the GitHub Release: attach the jar and its SHA-256 checksum; paste the changelog entry.
10. Publish the same jar to Modrinth and Hangar (and SpigotMC if desired) with the same changelog and
    correct game version and loader metadata (including Folia where supported).
11. Announce (Discord, Reddit r/admincraft, X) with a short demo GIF. Check each community's self-promotion rules first.
12. Triage issues for 48 hours after the release and prepare a patch release if a critical bug appears.

## Hotfix flow

1. Branch from the release tag: `fix/<short-description>`.
2. Fix with a regression test; update `CHANGELOG.md`.
3. Merge to `main`, then follow the release checklist for `vX.Y.(Z+1)`.

## Release notes template

```
## vX.Y.Z

Supported: Paper <versions>, Folia <versions or "not yet">, Java NN

### Highlights
- ...

### Added / Changed / Fixed
- ...

### Breaking changes (pre-1.0 only)
- ...

### Upgrade notes
- ...
```
