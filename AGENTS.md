# AGENTS.md

Instructions for AI coding agents (and human contributors) working on **ExSuperiorDungeons**.
Read this file fully before making any change. If a rule here conflicts with a request, ask the owner.

## 1. Project overview

ExSuperiorDungeons is a **free, open-source (MIT)** instanced dungeon plugin for **Paper-based** servers
(Paper, and Folia from v0.2.0). Parties enter private copies of a dungeon template, fight through
stages and bosses, and receive rewards. Players can retry after cooldowns.

- Name: `ExSuperiorDungeons`
- License: MIT
- Platforms: **Paper** (v0.1.0 onward) and **Folia** (v0.2.0 onward). Paper forks (for example Purpur)
  are best-effort. Spigot/CraftBukkit-only servers are **not** supported.
- Minecraft versions: **as many as technically feasible** (owner's policy). The range is defined in
  `gradle.properties` and documented in `docs/COMPATIBILITY.md` (see sections 3 and 5.6). Never widen or
  narrow it silently; the exact floor is proposed by the agent with evidence and approved by the owner.
- Repository: https://github.com/woxlo1/ExSuperiorDungeons (owner: `woxlo1`)
- Base package: `io.github.woxlo1.exsuperiordungeons`
- Repository name: `ExSuperiorDungeons`. The `Ex` prefix is part of the name everywhere the full name is used
  (plugin name, jar, data folder, package, permission nodes, docs). The short identifiers below are
  intentionally **not** prefixed: the command `/sdungeon`, its alias `/sdng`, and the `sdng_` instance prefix.
- Main command: `/sdungeon` (alias `/sdng`). Do NOT register a bare `/dungeon` command by default,
  because many competing plugins already use it.
- Instance naming prefix: `sdng_` (world names on Paper, slot/registry identifiers on Folia)

Non-goals for early versions: procedural dungeon generation, Spigot-only support, Bedrock-specific UI,
a built-in mob engine, a web editor.

**Platform-readiness rule:** although Folia is implemented in v0.2.0, **all code from v0.1.0 onward must
already be written to be Folia-ready** (section 5). Retrofitting is the expensive path; do not take it.

## 2. Golden rules

1. **English only in code.** Identifiers, comments, Javadoc, log messages, commit messages, PR
   titles, issue text, and documentation under the repository are written in English.
   Player-facing text is the only exception and lives in language files (see section 6).
2. **No hard-coded player-facing strings.** Everything a player or admin sees goes through the i18n service.
3. **Stay inside the roadmap.** Implement only what the current target version in `ROADMAP.md`
   lists. Do not add "nice to have" features. Propose them as issues instead.
4. **Fail closed.** When data is missing, invalid, or in an unexpected state (including an unsupported
   server version or platform), deny the action and log a clear warning. Never fall back to a
   permissive behavior.
5. **Never block the main/region thread** with file or network I/O.
6. **Never invent Paper or Folia APIs.** Verify every API call against the official Paper documentation
   (https://docs.papermc.io), the Paper/Folia Javadoc, and the Folia project documentation. If unsure,
   say so and ask. Behavior that differs between Paper and Folia must be verified for **both**.
7. **Small, reviewable changes, committed in small pieces.** The agent commits little by little
   (see "Commit granularity" in section 10). Never make one big commit for a whole task or milestone.
8. **The agent commits its own work in small commits and pushes it when authorized.** Allowed git
   commands: `git status`, `git diff`, `git log`, `git add <explicit paths>`, `git commit`, `git init`
   (only when the directory has no `.git`), `git push` to `origin`, `git remote -v`, and
   `git remote add origin <url>` with a URL supplied by the owner. **Forbidden:** `git tag`,
   `git merge`, `git rebase`, `git reset`, `git commit --amend`, `git stash`, `git clean`,
   `git checkout`/`git switch` to another branch, branch creation or deletion, `git config` changes,
   force options, and `--no-verify`. The owner still tags, publishes releases, and manages branches.
   Details are in section 10.
9. **Respect module boundaries.** The dependency rules in section 5.1 are enforced by the build and by
   architecture tests. Never weaken a rule to make code compile; move the code instead.
10. **No NMS or server internals outside `compat-*` modules.** If an operation needs them, add it to a
    `compat` interface and implement it per version.
11. **No artificial limits, no paid tier.** The project is fully free and unrestricted. Never hard-code
    caps on feature use (number of stages, missions, parties, or concurrent instances) and never gate
    features behind a "pro" mode. Server owners may configure their own limits for performance; such a
    limit must be an explicit config option whose default is unlimited or generous, documented, and
    enforced with a clear player-facing message.

## 3. Tech stack

- Language: Java. The **bytecode baseline** is the Java version required by the **oldest** supported
  Minecraft version (`release` flag in the convention plugin); the **toolchain** used to build may be newer.
  A jar built for an older baseline must run on newer Java versions required by newer Paper releases
  (for example Paper 26.x requires Java 25; Paper 1.21.x uses Java 21).
- **Version range policy: support as many Minecraft versions as technically feasible.** The newest bound is
  the latest stable Paper release. The **oldest bound (floor)** is the oldest version for which all of the
  following hold; the agent researches each point in the official docs and proposes the floor to the owner:
  1. The Paper API provides what the plugin needs (Adventure/MiniMessage, async teleport, the APIs used by
     the platform abstraction) without NMS hacks in `core` or `platform`.
  2. The Java baseline required by that version still allows the project's language features
     (records need Java 16+, sealed types need Java 17+). If supporting an older version would force a lower
     baseline, the agent reports the trade-off and waits for the owner's decision. It never silently
     lowers the baseline or drops records.
  3. The version can be run in CI smoke tests.
  Folia support applies only from the first Folia release for that version line and is listed separately in
  `docs/COMPATIBILITY.md`.
- Features that are unavailable on older versions **degrade gracefully** (the feature is disabled with a
  clear log line and documented in `docs/COMPATIBILITY.md`); they must not break the rest of the plugin.
  If graceful degradation is impossible, the version falls to `Unsupported` and the plugin fails closed.
- Build: Gradle with the Kotlin DSL, **multi-module**, Gradle wrapper committed, shared configuration in
  `build-logic/` convention plugins, version catalog in `gradle/libs.versions.toml`.
- Final artifact: one jar produced by the `plugin` module (shadow/shading only for the project's own
  modules and unavoidable libraries; see below).
- Plugin descriptor: `plugin.yml` unless the owner decides otherwise. Set `api-version` correctly.
  `folia-supported: true` is set **from v0.1.0 onward** so the descriptor never needs to change again.
  This is safe only because the platform guard (section 5.6) makes the plugin disable itself on Folia
  until the Folia exit criteria in `ROADMAP.md` (v0.2.0) are met. Never remove the guard before then.
  Verify in the docs whether the chosen descriptor type supports the flag.
- Text: Adventure + MiniMessage (provided by Paper).
- Config: YAML (Bukkit `YamlConfiguration` or equivalent) behind a thin adapter so `core` stays Bukkit-free.
- Tests: JUnit 5 for pure logic. Do not require a running server for unit tests.
- Architecture tests (for example ArchUnit, Apache-2.0) enforce package/module rules. Justify the
  dependency in the PR.
- Server smoke tests in CI use a headless test server (for example the `run-paper` Gradle plugin; verify
  current Folia support in its docs).
- Any new dependency must be justified in the PR description and have a MIT-compatible license.
- Prefer Paper's library loading over shading when a library is needed (verify in the docs).

## 4. Repository layout

```
.
├── AGENTS.md
├── ROADMAP.md
├── PROMPTS.md
├── README.md
├── CHANGELOG.md
├── LICENSE                          # MIT
├── settings.gradle.kts
├── build.gradle.kts                 # root: no code, only aggregate tasks
├── gradle.properties                # version, supported Minecraft range, Java baseline
├── gradle/libs.versions.toml
├── build-logic/                     # convention plugins (java, testing, shading, run-server)
├── .github/
│   ├── workflows/build.yml          # build + unit tests
│   ├── workflows/smoke.yml          # server smoke tests, version x platform matrix (from v0.2.0)
│   ├── ISSUE_TEMPLATE/bug_report.yml
│   └── pull_request_template.md
├── docs/
│   ├── TESTING.md                   # manual test checklist, per platform
│   ├── I18N.md                      # how to add a language
│   ├── COMPATIBILITY.md             # support matrix: version x platform x tier
│   └── adr/                         # architecture decision records (0001-....md)
├── api/                             # public API and events (thin, unstable before v1.0)
├── core/                            # pure logic. NO Bukkit/Paper/NMS imports
│   └── src/main/java/io/github/woxlo1/exsuperiordungeons/core/
│       ├── dungeon/                 # definitions (records), schema, validation, migrations
│       ├── party/                   # parties, join codes, size rules
│       ├── run/                     # run state machine, lives, timer, stages, objective contracts
│       ├── reward/                  # reward model, cooldown math, safe placeholder substitution
│       ├── i18n/                    # message keys, locale resolution, MiniMessage rendering
│       └── safety/                  # path safety, id validation, slot-bounds math
├── platform/                        # abstraction interfaces (Paper API types allowed, no NMS)
│   └── .../platform/
│       ├── scheduler/               # Scheduler (global / region / entity / async)
│       ├── instance/                # InstanceProvider, InstanceHandle, TemplateSource
│       ├── world/                   # block/entity/teleport operations used by core logic
│       └── detect/                  # platform and version detection
├── platform-paper/                  # Paper implementations (BukkitScheduler, WorldCopyProvider)
├── platform-folia/                  # Folia implementations (region schedulers, GridPasteProvider)
├── compat/
│   └── v<major>_<minor>/            # per-version adapters, only when really needed (NMS allowed here)
├── integration/                     # one module per soft dependency
│   ├── mythicmobs/
│   ├── placeholderapi/
│   ├── vault/
│   └── custom-items/                # ItemsAdder, Nexo, CraftEngine adapters
├── plugin/                          # entry point, wiring, commands, listeners, shaded final jar
│   ├── src/main/java/.../plugin/
│   └── src/main/resources/
│       ├── plugin.yml
│       ├── config.yml
│       ├── lang/en_US.yml
│       ├── lang/ja_JP.yml
│       └── dungeons/example.yml
└── (tests live next to each module: <module>/src/test/java/...)
```

Modules are introduced when the roadmap needs them. v0.1.0 creates `api`, `core`, `platform`,
`platform-paper`, `plugin`, and `build-logic`. Empty placeholder modules must not be added early.

## 5. Architecture rules

### 5.1 Module dependency rules (enforced)

```
plugin ──> platform-paper, platform-folia, compat-*, integration-*, api
platform-paper / platform-folia / compat-* / integration-* ──> platform ──> core
api ──> (Paper API only)        core ──> (no Bukkit, no Paper, no NMS, no api)
```

- `core` must not import `org.bukkit`, `io.papermc`, `net.minecraft`, or the `api` module.
  Adventure/MiniMessage API types are allowed in `core/i18n` only.
- `platform` exposes interfaces and small value types. It must not contain NMS.
- `platform-paper` and `platform-folia` must not depend on each other.
- NMS/server internals are allowed only in `compat-*` modules.
- `integration-*` modules must be optional at runtime: the plugin must start when the third-party
  plugin is missing, and must never throw `NoClassDefFoundError` because of it.

### 5.2 Run state machine

- **The run state machine is the single source of truth**, and it lives in `core/run`. States:
  `OPEN -> STARTING -> RUNNING -> COMPLETED | FAILED -> CLEANUP -> CLOSED`.
  Define in one place which actions are allowed in each state. No other class may decide this on its own.
- Run state is accessed from multiple threads on Folia. State transitions must be atomic and
  thread-safe (single owner object with explicit synchronization or atomic state; document the choice).
  Listeners and tasks never mutate run state directly; they call the run object.

### 5.3 Extension points are interfaces

Even when only one implementation exists:
`InstanceProvider`, `Objective`, and later `MobProvider` / `ItemProvider` / `TemplateSource`.

- `InstanceProvider` must **not** assume "one instance = one world". It returns an `InstanceHandle`
  (world reference, origin, bounds, and an opaque id). Paper's `WorldCopyProvider` returns a dedicated
  world with origin `(0, 0, 0)`; Folia's `GridPasteProvider` (v0.2.0) returns a slot in a shared world.
- All coordinates in dungeon files are **relative to the instance origin**. Code converts to absolute
  locations only through `InstanceHandle`. Absolute coordinates in dungeon files are a validation error.

### 5.4 Scheduler and threading

- **Only the `platform` implementation modules may call Bukkit or Folia schedulers.** Everything else uses
  the project's `Scheduler` abstraction, which offers four execution contexts:
  `runGlobal(task)`, `runAt(location, task)`, `runFor(entity, task, retired)`, `runAsync(task)`,
  plus delayed and repeating variants and cancellable handles.
- The Paper implementation maps all contexts onto the main thread (async onto the async scheduler).
  The Folia implementation maps them to the global, region, entity, and async schedulers.
- Rules that hold on **both** platforms (so the code is correct on Folia by construction):
  - Touch a block, chunk, or entity only from the context that owns it (`runAt` / `runFor`).
  - Never assume a task runs on "the main thread" or that two tasks never run concurrently.
  - Teleport with the async teleport API through a `platform` method; never block waiting for it.
  - Never call Bukkit API from async tasks except APIs documented as thread-safe.
  - Do not use the Bukkit scoreboard API (broken on Folia). Use Adventure boss bars, action bars, and titles.
  - Do not use `Bukkit.getOnlinePlayers()`-style global iteration to mutate players; resolve players
    through the run/party and schedule per-entity work.
  - Shared mutable state must be thread-safe by design (immutable records, concurrent collections, or
    a single owning object). No static mutable state except the plugin instance holder (if needed).
- Do not create or unload worlds on Folia. World creation/unload is exclusive to `WorldCopyProvider`
  and is only selected on platforms where it is supported (verified at runtime by platform detection).

### 5.5 Decision logic lives in one place

- Permission/decision logic lives in one place per concern (for example, a single class decides whether
  a player may join a dungeon). Do not duplicate checks in listeners and commands.
- **Config and dungeon files are versioned** (`config-version`, `schema-version`). Changing a format
  requires a migration or a documented breaking change in `CHANGELOG.md`.
- **Validation errors must be actionable:** include the file path, the key path, and what is wrong.
- **Public API (`api` module)** is not stable before v1.0, but keep it small and document changes.

### 5.6 Version and platform compatibility

- Compile `platform-*` and `plugin` against the **oldest** supported Paper API; use only API that exists
  across the whole supported range. Anything newer goes behind a `compat` interface or a runtime feature
  check, never a try/catch on random exceptions.
- Version-specific code lives in `compat/v<major>_<minor>` and is selected at startup by the detection
  code in `platform/detect` through `ServiceLoader`. The selected implementation is logged at `info` level.
- If no compat implementation matches the running server, **fail closed**: log a clear `severe` message
  and either run in a documented reduced mode or disable the plugin. Never guess.
- A version or platform is called **supported** only when `docs/COMPATIBILITY.md` lists it with the tier
  `Supported` (CI smoke test green and manual checklist passed). Other tiers: `Best-effort`, `Unsupported`.
- Detect the platform (Paper vs Folia) at runtime by feature detection (for example checking for a
  Folia-only class), not by parsing the server name string alone.
- Until Folia support is released, the plugin must detect Folia at startup and refuse to enable with
  a clear message. After release, the Folia-specific code path is selected by the same detection.
- Architecture decisions that affect more than one module are recorded in `docs/adr/NNNN-title.md`
  (context, decision, consequences). Propose an ADR instead of silently deciding.

## 6. Internationalization (i18n)

- All player-facing and admin-facing text uses **MiniMessage** strings from language files in
  `plugin/src/main/resources/lang/<language>_<COUNTRY>.yml` (for example `en_US.yml`, `ja_JP.yml`).
  On first start, language files are copied to `plugins/ExSuperiorDungeons/lang/` without
  overwriting edits made by server owners.
- **Keys** use lowercase dot notation grouped by feature, for example
  `party.created`, `run.failed.no-lives`, `command.error.no-permission`.
- **Chat message prefix.** Chat messages sent by the plugin to players and admins start with a prefix,
  defined once in the language files under the key `prefix` (default:
  `<dark_gray>[<aqua>ExSD</aqua>]</dark_gray> `; server owners may edit it, even set it empty).
  - The `MessageService` adds the prefix automatically to chat messages; code never concatenates it by hand.
  - Boss bars, titles, action bars, and item/GUI text are **not** prefixed. Message definitions that
    must not be prefixed are marked explicitly in the service API, not by string tricks.
  - Console and log messages are not prefixed (the server logger already shows the plugin name).
  - `prefix` is a normal key: it must exist in `en_US.yml` and `ja_JP.yml` and is covered by the key-parity test.
- **Placeholders** use MiniMessage tags resolved via `TagResolver` (for example `<player>`, `<dungeon>`),
  never string concatenation of translated fragments.
- **Locale resolution order:** player's client locale (if a matching file exists) ->
  server default locale from `config.yml` -> `en_US`.
- `en_US.yml` is the source of truth and must contain every key. Other files may be partial; missing keys
  fall back to `en_US`.
- **Every new message key must be added to `en_US.yml` and `ja_JP.yml` in the same commit.**
  If the agent writes the Japanese text, mark it for human review in the PR description.
- A unit test must fail if `en_US.yml` is missing a key that the code references, or if a
  language file contains keys that do not exist in `en_US.yml`.
- Console/log messages are **English only** and are not translated (easier support).
- Do not translate command names, permission nodes, config keys, or dungeon file keys.
- Document how to add a language in `docs/I18N.md`.

## 7. Coding conventions

- Java style: 4-space indentation, no tabs, line length 120, braces always required.
- Names: classes `PascalCase`, methods/fields `camelCase`, constants `UPPER_SNAKE_CASE`,
  packages lowercase.
- Prefer immutable data (records) for definitions parsed from config.
- Use `Optional` for return values that may be absent; never return `null` collections.
- Comments explain **why**, not what. Public classes and methods get concise Javadoc in English.
- No `TODO` without an issue reference: `// TODO(#123): ...`.
- Log levels: `info` for lifecycle, `warning` for recoverable problems, `severe` for failures that
  disable a feature. Never log secrets. Do not spam the console in loops.
- Handle exceptions at boundaries (commands, listeners, scheduled tasks). Never swallow an exception silently.
  Exceptions thrown inside scheduled tasks must be caught and logged at the task boundary.

## 8. Safety rules (very important)

The plugin creates and **deletes world folders** (Paper) and **clears regions of a shared world** (Folia).
A bug here can destroy a server.

### 8.1 Deleting instance worlds (Paper, `WorldCopyProvider`)

Before deleting any directory, verify ALL of the following:

1. The directory is a **direct child** of the server's world container.
2. Its name **starts with `sdng_`**.
3. It is **not a symbolic link** and its canonical path stays inside the world container.
4. It is not a currently loaded world (unload first and confirm).

Run a **startup sweep** that removes leftover `sdng_` instance worlds from previous crashes.
Log every deletion at `info` level.

### 8.2 Clearing instance slots (Folia, `GridPasteProvider`, v0.2.0)

- Slots are allocated by one allocator that guarantees non-overlapping bounds with a safety margin.
  The allocation registry is persisted (async I/O) so that a crash does not leak slots.
- Clearing is **bounds-limited**: only blocks and entities inside the slot's own bounds may be modified.
  The clear routine must refuse any region that is not exactly an allocated slot (fail closed).
- The shared instance world is dedicated to the plugin (never a player's regular world), and its
  name must start with `sdng_`. The plugin must refuse to use any other world for slots.
- A **startup sweep** clears every slot recorded in the registry and any content found in the dedicated
  world outside registered slots, logging each action at `info` level.
- Slot-bounds math lives in `core/safety` and is unit-tested (overlap, margin, off-by-one, negative coordinates).

### 8.3 General

- Template worlds/files are **read-only**: the plugin must never write to or delete a template.
- Dungeon ids and any user-provided path segment must be validated (`[a-z0-9_-]+`) to prevent path traversal.
- Rewards that run console commands must substitute placeholders safely (no raw player-controlled strings).
- Treat player input and dungeon files as untrusted.
- Never call world creation or unload APIs on a platform that does not support them.

## 9. Testing

- Unit-test pure logic in `core`: the run state machine, dungeon validation, join code generation,
  cooldown math, i18n key parity, path safety checks, slot-bounds math.
- **Architecture tests** fail the build when: `core` imports Bukkit/Paper/NMS; a class outside the
  `platform-*` modules references a Bukkit/Folia scheduler; NMS is referenced outside `compat-*`;
  `platform-paper` and `platform-folia` reference each other.
- **Contract tests**: a shared test suite for `InstanceProvider` and `Scheduler` semantics that every
  implementation must pass (where a headless test environment allows; otherwise covered by smoke tests).
- Every bug fix should include a regression test when practical.
- Keep a manual test checklist in `docs/TESTING.md` for behavior that needs a real server
  (instance creation, cleanup after crash, disconnect/reconnect). The checklist is repeated **per platform**
  once more than one platform is supported.
- CI (`.github/workflows/build.yml`) must run `./gradlew build` (compile + tests + architecture tests)
  on every push and pull request. From v0.2.0, `smoke.yml` starts a test server per supported
  (version x platform) pair, loads the plugin, runs a minimal scripted scenario, and fails on errors in the log.
- Do not mark a task complete if the build or tests fail.

## 10. Git workflow and commit rules

### Branches

- `main` is always releasable. The owner should not commit directly to `main` once the first release exists
  (the initial scaffold commit is the only exception).
- Work on short-lived branches: `feat/<short-description>`, `fix/<short-description>`,
  `docs/<short-description>`, `refactor/<short-description>`, `chore/<short-description>`.
- Prefer squash merges. The squash commit message must follow the convention below.

### Commit message format (Conventional Commits, English only)

```
<type>(<scope>): <subject>

<body>

<footer>
```

- **type:** `feat`, `fix`, `docs`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`
- **scope (optional):** `core`, `api`, `platform`, `paper`, `folia`, `compat`, `integration`, `plugin`,
  `scheduler`, `i18n`, `dungeon`, `party`, `run`, `instance`, `reward`, `command`, `config`, `deps`, `release`
- **subject:** imperative mood, lowercase first letter, no trailing period, at most 72 characters
  (`add`, not `added` or `adds`).
- **body (optional):** explain **why** the change is needed and any trade-offs. Wrap at 72 characters.
- **footer (optional):** `Closes #12`, `Refs #34`, and `BREAKING CHANGE: <description>` when applicable.

Good examples:

```
feat(paper): add template world copy provider
fix(run): prevent duplicate reward on completion
refactor(platform): extract instance handle from world reference
test(core): cover transitions into cleanup state
build: add architecture tests for module boundaries
docs(i18n): document how to add a language
chore(release): v0.1.0
```

Bad examples: `update`, `fix bug`, `WIP`, `Added stuff.`, commit messages in any language other than English.

### Commit granularity (small commits, little by little)

The owner wants a history of **many small commits**, made by the agent as it works, not one large commit per
task or milestone.

- **One logical change per commit.** An interface, one implementation, one test class, one doc update,
  one config key: each is its own commit when it stands on its own.
- **Target size:** roughly 1-5 files and under about 200 changed lines per commit (generated files and
  language files excluded). If a commit would exceed this, split it. If it cannot be split, say why.
- **Tests with the code they test** may share a commit only when both are small; otherwise commit the
  test separately right after the code (`test(...)`), or before it when working test-first.
- **Language files:** the `en_US.yml` and `ja_JP.yml` entries for a feature go in the same commit as the
  code that uses the keys (see section 6), but keep each feature's commit small.
- **Docs, changelog, and refactoring** are separate commits from behavior changes. Module moves and file
  renames are their own commits with no content changes.
- **Every commit builds and passes tests on its own.** Commit in an order such that each commit compiles
  when applied in sequence. Never commit code that only works together with a later commit.
- **Never bundle** unrelated work to reduce the number of commits. A long list of small commits is the
  expected output of a milestone (often 10-30 commits).
- **Continuous by default:** when the prompt says "Continue without stopping" (all prompts in `PROMPTS.md` do),
  the agent works through every step without pausing, except where the prompt requires questions or an
  approval. It commits as it goes and ends with the list of commits it made (`git log --oneline`).
- **Checkpoints (opt-in):** when the owner writes "stop after each step", the agent stops after each numbered
  step (or logical unit), reports the commits made for **that step only**, and continues only after the
  owner says "continue".

### How the agent commits

- **The agent makes the commits itself**, as it finishes each logical unit, and pushes to `origin` when
  the owner authorizes it. The owner reviews the history.
- **Before every commit:**
  1. Build and run the tests relevant to the change (the full `./gradlew build` before the last commit of a
     step or milestone). Never commit when they fail.
  2. Run `git status` and `git diff` to review exactly what changed.
  3. Stage with **explicit paths** (`git add path/one path/two`). Never use `git add -A`, `git add .`, or
     `git commit -a`.
  4. Check the staged set (`git diff --cached --stat`) for files that must never be committed (see
     "Commit hygiene"). Unstage and fix `.gitignore` if any appear.
- **Message:** English Conventional Commits as defined above, with a body when the "why" is not obvious.
- **Identity:** use the identity already configured in git. If none is configured, stop and ask the owner.
  Never change git configuration.
- **No repository yet:** if the directory has no `.git`, run `git init` once, then commit the first scaffold
  in small commits. Add an `origin` remote only with a URL supplied by the owner, then push only when
  authorized.
- **Branches:** commit on the current branch. If the current branch is `main` and a release already exists
  (see "Branches"), stop and ask the owner to create a work branch. Do not create or switch branches.
- **Release preparation** (version bump, changelog entry for the release, release notes draft) is left
  **uncommitted**. The owner makes the `chore(release)` commit after manual testing, then tags and publishes.
  The agent proposes the commit message.
- **At the end of every task** the agent reports the commits it made (`git log --oneline` of this session)
  and confirms the working tree is clean, or lists any intentionally uncommitted files and why.

Example of the final report:

```
Commits made in this session:

a1b2c3d feat(platform): add instance provider and instance handle
d4e5f6a feat(paper): add template world copy provider
b7c8d9e test(core): cover path safety checks
Working tree: clean
```

### Commit hygiene

- One logical change per commit. Do not mix refactoring with behavior changes.
- Each commit should build. Do not commit broken code to a shared branch.
- Never commit: server jars, world data, `run/` directories, build output, secrets, IDE files.
  Verify `.gitignore` covers them before the first commit, and tell the owner if any such file appears in the
  working tree.
- Never rewrite history (no amend, rebase, reset) and never force anything. If a commit was a mistake, tell
  the owner instead of fixing it with a history change; a follow-up `revert` or fix commit is fine.

### Pull requests

- Title follows the commit convention.
- Description includes: what changed, why, how it was tested, **platforms and Minecraft versions affected**,
  and i18n impact (new keys, Japanese text needing review).
- Update `CHANGELOG.md` under `## [Unreleased]` for any user-visible change.
- Link the related issue.

## 11. Releases

Release plans per version and the release checklist are in `ROADMAP.md`.
Summary of the rules:

- Versioning follows Semantic Versioning. Before 1.0, minor versions may contain breaking changes
  (documented in the changelog).
- Tags are annotated and named `vMAJOR.MINOR.PATCH` (for example `v0.1.0`).
- `CHANGELOG.md` follows the "Keep a Changelog" format.
- Every release states the supported (version x platform) matrix and the Java requirement; the matrix
  must match `docs/COMPATIBILITY.md`.
- Only the owner publishes releases. The agent prepares the changelog entry and the checklist, nothing more.

## 12. How an agent should work

1. Read this file and `ROADMAP.md`. Identify the target version and the specific task.
2. If requirements are ambiguous, ask **one focused question** before writing code.
3. Propose a short plan (modules and files to touch, new classes, tests, **platforms/versions affected**)
   for non-trivial tasks. Wait for approval if the change touches instance creation/deletion or slot
   clearing, the run state machine, file formats, module boundaries, or the compat layer.
4. Implement in small steps, running the build and tests after each step. Pause for a checkpoint
   only if the owner asked for it (see "Commit granularity" in section 10).
5. Update documentation, language files, `docs/COMPATIBILITY.md` (if support changes), and
   `CHANGELOG.md` as part of the same change.
6. Finish with a brief summary: what changed, what was tested, what remains, and any assumption made.
   State explicitly which behavior is **not** verified on Folia or on older/newer Minecraft versions.
   End with the list of commits made in this session (section 10).
7. If something in this file seems wrong or outdated, point it out instead of silently deviating.

## 13. Definition of done

- Builds and tests pass locally and in CI, including architecture tests.
- No hard-coded player-facing strings; `en_US.yml` and `ja_JP.yml` updated.
- Code and comments are in English.
- No Bukkit/NMS in `core`, no scheduler calls outside `platform-*`, no NMS outside `compat-*`.
- Threading rules in section 5.4 are respected (code is correct if tasks run concurrently on different threads).
- The work is committed by the agent in small commits whose messages follow section 10, each one building on
  its own, and the working tree is clean (release preparation excepted). Nothing was tagged or published.
- Safety rules in section 8 are respected.
- Documentation, compatibility matrix, and changelog updated when behavior or support changes.
- No scope creep beyond the target version in `ROADMAP.md`.
