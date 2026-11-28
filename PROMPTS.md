# PROMPTS.md

Prompts to give to an AI coding agent (for example Claude Code). Put `AGENTS.md` and `ROADMAP.md`
in the repository root first, then paste the prompts in order. Replace the placeholders in `<...>`.

**The agent never commits.** Every prompt forbids git commands that modify the repository and asks for a
"Suggested commits" section instead. You review the changes and make the commits yourself.

**Commits are small and frequent, and the agent does not stop between steps.** Every prompt below ends with
"Continue without stopping" and implicitly includes the "Commit granularity" rules in AGENTS.md section 10:
the agent works through all steps in one go (stopping only to ask the questions or wait for the decisions
that a prompt requires) and ends with a long, ordered list of small "Suggested commits", each one building on
its own. If you prefer to commit step by step instead, delete the last line of the prompt and write
"stop after each step"; the agent then gives the commits for each step and waits for "continue".

Order of work: **M0 -> M1 -> M2 -> M3 -> M4** finishes v0.1.0 (Paper only, Folia-ready architecture).
**P0 -> P1 -> P2 -> P3 -> P4** finishes v0.2.0 (Folia and multiple Minecraft versions).

---

# Part A - v0.1.0 (Paper, Folia-ready architecture)

## M0. Kickoff prompt (scaffold)

```
You are the lead developer of ExSuperiorDungeons, a free, MIT-licensed instanced dungeon plugin
for Paper-based servers (Paper in v0.1.0, Folia and multiple Minecraft versions in v0.2.0).

First, read AGENTS.md and ROADMAP.md in the repository root and follow them strictly.
All code, comments, Javadoc, log messages, commit messages, and documentation must be in English.
Player-facing text must go through the i18n service (MiniMessage language files).

Facts already decided (do not ask about them): the GitHub repository is
https://github.com/woxlo1/ExSuperiorDungeons, the owner is woxlo1, and the base package is
io.github.woxlo1.exsuperiordungeons. My version policy is: support as many Minecraft versions as
technically feasible (AGENTS.md section 3).

Before writing code, research the official Paper/Folia documentation and report to me in a single message,
then wait for my answers:
1. A proposed version range: the newest bound, and the oldest bound (floor) with the evidence for each
   criterion in AGENTS.md section 3 (API availability, Java baseline, CI feasibility). For every
   version line between floor and newest, list the Java version it needs and, if it exists, the first
   Folia release. If supporting an older version would force a lower Java baseline (records need Java 16+),
   show me the trade-off. Ask me which single version I develop and test against first.
2. Should the plugin descriptor be plugin.yml (default) or paper-plugin.yml? Check the official docs
   and tell me whether the chosen descriptor supports the folia-supported flag. The descriptor must
   contain folia-supported: true from the start (the Folia startup guard keeps the plugin disabled on Folia).
3. Verify in the official Paper docs and tell me: the correct Paper API dependency coordinates and
   api-version for the oldest and newest version in my range, and whether one jar can legally span the
   range with a single Java bytecode baseline.

After I answer, scaffold the project for version v0.1.0 ONLY:
- Gradle (Kotlin DSL) MULTI-MODULE project with the wrapper, a version catalog, and build-logic
  convention plugins. Java toolchain/release flags per AGENTS.md section 3.
  Modules to create now: api, core, platform, platform-paper, plugin. Do NOT create platform-folia,
  compat-*, or integration-* modules yet.
- gradle.properties holds: project version 0.1.0-SNAPSHOT, the supported Minecraft range, the Java baseline.
- MIT LICENSE, README.md (English: what it is, status "pre-release", supported platforms/versions,
  install, build), CHANGELOG.md with an [Unreleased] section, .gitignore.
- GitHub Actions workflow build.yml that runs ./gradlew build on push and pull request.
- Issue template for bug reports (plugin version, server software and version, Java version, steps to
  reproduce, logs) and a pull request template that includes an i18n impact section and a
  "platforms/versions affected" section.
- Architecture tests that enforce AGENTS.md section 5.1 and 9 (core has no Bukkit/Paper/NMS imports;
  no scheduler calls outside platform-* modules; no NMS outside compat-*; platform-paper and
  platform-folia do not reference each other). Justify the test library in your summary.
- Skeletons only, in the module layout from AGENTS.md section 4:
  - core/run: RunState enum and a thread-safe state machine with the allowed-transition table and
    unit tests for every allowed and forbidden transition
  - core/i18n: message keys and locale resolution (player locale -> server default -> en_US),
    the chat message prefix (key "prefix", added automatically by MessageService to chat messages only,
    per AGENTS.md section 6), en_US.yml and ja_JP.yml with a few starter keys (files in plugin/src/main/resources/lang),
    and a unit test for key parity
  - core/safety: placeholder for PathSafety (interface and tests come in M1)
  - platform/scheduler: the Scheduler interface with four contexts (global, location, entity, async)
    and delayed/repeating variants; platform-paper: its implementation
  - platform/detect: platform detection (Paper vs Folia) by feature detection; on Folia the plugin
    must log a clear message and refuse to enable
  - plugin: main class that loads config and initializes services; /sdungeon (alias /sdng) with
    "help" and "version" subcommands
- docs/I18N.md, docs/TESTING.md, docs/COMPATIBILITY.md (with the matrix filled in from my answers),
  and docs/adr/0001-module-structure.md recording the module layout and dependency rules.

Rules for this session:
- Do not implement any feature beyond the skeleton above.
- Do not invent Paper or Folia APIs. If you are unsure about an API, say so and ask.
- NEVER commit. Do not run git add, git commit, git push, git tag, or any git command that modifies
  the repository. Read-only commands (git status, git diff, git log) are fine. I make all commits myself.
- Run ./gradlew build after each step and fix failures before continuing.
- At the end, give a short summary: what was created, what you verified, what assumptions you made,
  and what the next milestone (M1) will cover. Then add a "Suggested commits" section: an ordered list
  of commits, each with a full Conventional Commits message (English) and the exact files it should contain,
  following AGENTS.md section 10.
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## M1. Instance provider, instance worlds, and cleanup

```
Read AGENTS.md and ROADMAP.md. We are working on v0.1.0, milestone M1: instances.

Implement:
1. In the platform module: an InstanceProvider interface and an InstanceHandle value type
   (world reference, origin, bounds, opaque id), per AGENTS.md section 5.3. The interface must NOT assume
   "one instance = one world" even though the only implementation in this version does.
2. In platform-paper: WorldCopyProvider (no Multiverse dependency).
   - Copy the template folder asynchronously; never do file I/O on the main thread.
   - After copying, remove files that must not be duplicated (for example uid.dat and session.lock).
   - Create the world via the Scheduler abstraction, with a name prefixed "sdng_".
   - Disable autosave for instance worlds.
   - Tear down: move players out, unload the world, confirm it is unloaded, then delete the folder.
3. In core/safety: a path safety utility used by every deletion, implementing AGENTS.md section 8.1
   (direct child of the world container, "sdng_" prefix, no symlinks, canonical path check).
   Unit-test it thoroughly, including traversal attempts and symlinks where the test environment allows.
4. A startup sweep that deletes leftover "sdng_" worlds on enable and logs each deletion at info level.
5. Dungeon definition loading from dungeons/<id>.yml (id, display-name, template, spawn) with
   schema-version. ALL coordinates are RELATIVE to the instance origin; absolute coordinates are a
   validation error. Definitions are immutable records in core/dungeon.
   Add /sdungeon admin validate <id|all> producing actionable errors (file, key path, problem).
6. A temporary admin command (/sdungeon admin test-instance <id>) that creates an instance,
   teleports the admin in (through the platform teleport abstraction), and removes it on exit.
   Mark it as internal in the code.
7. A contract test suite skeleton for InstanceProvider (what every implementation must guarantee:
   handle bounds contain the spawn, teardown is idempotent, templates are never modified).

Constraints: follow AGENTS.md. All messages in en_US.yml and ja_JP.yml. NEVER commit or run any git
command that modifies the repository.
Update docs/TESTING.md with manual cases for: normal teardown, server crash mid-instance followed
by restart, missing template, invalid dungeon file, absolute coordinates in a dungeon file.
Verify every Paper API call in the official docs/Javadoc, and note for each API you use whether it is
known to work on Folia (this affects v0.2.0).
Finish with a summary, any risks you see, and a "Suggested commits" section (ordered commits with full
English Conventional Commits messages and the exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## M2. Parties and run lifecycle

```
Read AGENTS.md and ROADMAP.md. We are working on v0.1.0, milestone M2: parties and run lifecycle.

Implement:
1. Parties (core/party): create for a dungeon, short join code, join, leave, leader transfer on leader
   leaving, min/max size from the dungeon file, ready check before start (all members confirm,
   configurable timeout, leader can cancel), leader starts the run.
2. The run lifecycle using the existing state machine: OPEN -> STARTING -> RUNNING ->
   COMPLETED | FAILED -> CLEANUP -> CLOSED. All "is this action allowed now?" decisions must go
   through the state machine, nowhere else. The run object is the only mutator of run state and must
   be thread-safe (AGENTS.md section 5.2).
3. Team lives, a time limit, and a boss bar showing remaining time (Adventure boss bar, no Bukkit
   scoreboard). Failing (no lives or timeout) moves to FAILED.
4. Disconnect handling: reconnect grace period (configurable); after it expires the player is treated as having left.
5. CLEANUP always runs: removes the instance, clears mobs/drops/projectiles, and releases the party,
   even when the run failed or an exception occurred.
6. Commands (in plugin): /sdungeon open|join|leave|start|exit and /sdungeon party info.
   Permission nodes under exsuperiordungeons.*. All text via i18n.
7. Every per-player action (messages, teleports, boss bar updates) is scheduled through the Scheduler
   abstraction using the entity context; every location-bound action uses the location context.

Tests: state machine edge cases (including concurrent transition attempts), join code uniqueness/format,
party size limits, lives and timer logic (pure logic in core, no Bukkit).
Update docs/TESTING.md with manual cases (leader leaves, all players disconnect, timeout, server stop mid-run).
NEVER commit or run any git command that modifies the repository.
End with a summary, risks, and a "Suggested commits" section (ordered commits with full English
Conventional Commits messages and the exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## M3. Stages, objectives, rewards, cooldowns

```
Read AGENTS.md and ROADMAP.md. We are working on v0.1.0, milestone M3: stages and rewards.

Implement:
1. The Objective contract (core/run) plus two implementations: kill-all (all mobs spawned for the stage
   are dead) and kill-boss (one boss mob, configurable vanilla type and health). Entity access goes
   through the platform abstraction.
2. Stage progression: stages run in order; completing the last stage moves the run to COMPLETED.
   Mob spawn points come from the dungeon file as RELATIVE coordinates (vanilla mobs only in v0.1).
3. Rewards on completion (core/reward): per-player commands and items. Console commands must use safe
   placeholder substitution ({player}, {dungeon}) with validated values only. Item delivery is scheduled
   in the entity context.
4. Cooldowns per player and dungeon (persisted to disk using async I/O). Entering during a cooldown is
   denied with a clear message showing the remaining time.
5. Extend /sdungeon admin validate to cover stages, objectives, rewards, run hooks, and cooldown settings.
   Add run hooks (commands on start, completion, and failure) using the same safe placeholder
   substitution as rewards, and /sdungeon admin reload (reloads config, language files, and dungeon
   definitions; runs in progress keep the definition they started with). Add a manual test case for reload
   during an active run.
6. Add an example dungeon (dungeons/example.yml) plus a small template world instruction in the docs
   (do not commit large binary worlds; document how to create or download a sample).

All messages in en_US.yml and ja_JP.yml. Unit-test objectives, cooldown math, and placeholder substitution.
Follow AGENTS.md (fail closed, no main-thread I/O, threading rules in section 5.4).
NEVER commit or run any git command that modifies the repository. End with a summary and a
"Suggested commits" section (ordered commits with full English Conventional Commits messages and the
exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## M4. Hardening and release preparation

```
Read AGENTS.md and ROADMAP.md. We are finishing v0.1.0, milestone M4: hardening and release prep.

Implement and verify:
1. Exploit guards inside instances: configurable blocked-commands list; block ender pearl and chorus
   fruit teleports out of the instance; prevent item dropping/pickup abuse if configured; prevent
   players from leaving the instance by unintended means.
2. Review every code path that deletes files or worlds against AGENTS.md section 8.
3. Review threading: confirm there is no file I/O on the main thread, no Bukkit API calls from async
   tasks, and that every listener and task respects the context rules in AGENTS.md section 5.4.
   Produce a short "Folia readiness" report listing every place that would break on Folia.
4. Review i18n: confirm there are no hard-coded player-facing strings; key parity test passes.
5. Confirm the architecture tests pass and cover the rules in AGENTS.md section 9.
6. Documentation: README (install, configure, build a first dungeon, commands, permissions),
   docs/TESTING.md filled in, docs/I18N.md complete, docs/COMPATIBILITY.md up to date.
7. Prepare (do not publish) the release: CHANGELOG.md entry for v0.1.0, version bump to 0.1.0,
   and a draft of the GitHub release notes using the template in ROADMAP.md.
8. Walk through the "Exit criteria" for v0.1.0 in ROADMAP.md and report which are met, which are not,
   and what I must test manually on a real server.

Do not add features outside v0.1.0. NEVER commit, push, tag, or publish. Provide a final report listing
risks and known limitations, and a "Suggested commits" section (ordered commits with full English
Conventional Commits messages and the exact files for each, including the chore(release) commit message
the owner can use after manual testing).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

# Part B - v0.2.0 (Folia and multiple Minecraft versions)

## P0. Design spike (no production code)

```
Read AGENTS.md and ROADMAP.md. We are starting v0.2.0, milestone P0: design spike.
This milestone produces documents only. Do not write production code.

Research (official docs and Javadoc only; say clearly what you could not verify):
1. What Folia currently supports and does not support for world creation, world loading/unloading,
   chunk loading, and block/entity access across regions, for each Minecraft version in my range.
2. Options for pasting a dungeon template into a shared world on Folia without creating a world,
   for example: reading template region data directly, vanilla structure NBT, or an optional
   WorldEdit/FAWE adapter. For each option: dependency impact, license, performance, chunk-loading
   behavior, cross-region concerns, how it fits InstanceProvider/InstanceHandle.
3. How the shared instance world is created/loaded on Folia given that runtime world creation is
   restricted (for example through server-level configuration), and what the user must set up.
4. How slots should be laid out (spacing, margin, region alignment) so concurrent instances do not
   share a Folia region unnecessarily.
5. Which of our current Paper API calls are broken or behave differently on Folia (use the Folia
   readiness report from M4 if it exists).

Deliver:
- docs/adr/0002-folia-instance-strategy.md with options, a recommendation, and consequences.
- docs/adr/0003-version-compat-strategy.md covering version detection, ServiceLoader selection,
  the compile baseline, and the fail-closed behavior.
- A list of open questions for me.
Wait for my decision before any implementation. NEVER commit or run any git command that modifies the
repository. End with a "Suggested commits" section.
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## P1. Compat layer and version matrix

```
Read AGENTS.md and ROADMAP.md. We are working on v0.2.0, milestone P1: multiple Minecraft versions.
The accepted ADRs are in docs/adr/.

Implement:
1. Version detection in platform/detect and ServiceLoader-based selection of compat implementations,
   per ADR 0003 and AGENTS.md section 5.6. Fail closed on an unmatched version with an actionable message.
2. Create compat/v<major>_<minor> modules ONLY for operations where the common Paper API is
   insufficient across my declared range. For each one, justify why in the PR notes and keep the
   interface in platform small.
3. Make the build compile against the oldest supported Paper API; add a Gradle task that verifies the
   jar does not reference classes missing in the oldest version where feasible.
4. CI: add .github/workflows/smoke.yml with a matrix of versions (Paper only at this milestone):
   start a headless server with the built jar, run a minimal scripted scenario (plugin enables, example
   dungeon validates, test instance is created and removed), and fail on ERROR/exception lines in the log.
5. Fill in docs/COMPATIBILITY.md from the actual results. Do not mark a version Supported unless
   its smoke test passes.

Do not implement Folia in this milestone. All messages in en_US.yml and ja_JP.yml. NEVER commit or run
any git command that modifies the repository. End with a summary, risks, and a "Suggested commits"
section (ordered commits with full English Conventional Commits messages and the exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## P2. Folia scheduler and thread-safety audit

```
Read AGENTS.md and ROADMAP.md. We are working on v0.2.0, milestone P2: Folia scheduling.

Implement:
1. The platform-folia module (depends only on platform, never on platform-paper) with a Scheduler
   implementation mapped to the Folia global, region, entity, and async schedulers. Verify every call in
   the official Folia documentation and Javadoc; say so if something cannot be verified.
2. Runtime selection between platform-paper and platform-folia in the plugin module through
   platform detection. Replace the "refuse to enable on Folia" guard with proper selection, but keep
   the plugin disabled on Folia until the instance provider from P3 exists (fail closed).
3. A thread-safety audit of the whole code base: every listener, task, and shared structure. Report
   findings in a table (location, problem, fix) and fix what is in scope. Add regression tests where
   practical, including concurrent state machine and cooldown access.
4. Contract tests for Scheduler semantics that run against both implementations where a headless
   environment allows.

NEVER commit or run any git command that modifies the repository. End with a summary, risks, and a
"Suggested commits" section (ordered commits with full English Conventional Commits messages and the
exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## P3. GridPasteProvider for Folia

```
Read AGENTS.md (especially sections 5.3, 5.4, and 8.2) and ROADMAP.md. We are working on v0.2.0,
milestone P3: Folia instances. The accepted ADR 0002 defines the paste strategy; follow it exactly.
If something in the ADR proves wrong, stop and tell me instead of deviating.

Implement:
1. Slot allocator in core/safety (pure logic): non-overlapping bounds with margin, deterministic
   allocation, release, negative coordinates. Unit-test it exhaustively.
2. A persisted slot registry (async I/O, crash-safe write) used by the startup sweep.
3. GridPasteProvider in platform-folia implementing InstanceProvider and returning InstanceHandle for a
   slot in the dedicated shared world (name prefix "sdng_"). Paste and clear must be bounds-limited,
   region-thread-correct, and chunked so that no single task blocks a region thread for long.
4. Startup sweep per AGENTS.md section 8.2 (log each action at info level).
5. Wire it into the plugin so that Folia selects GridPasteProvider and Paper keeps WorldCopyProvider.
6. Run the InstanceProvider contract tests against both providers.
7. Extend docs/TESTING.md with Folia cases: normal teardown, crash mid-run and restart, three
   concurrent instances in different regions, shared world misconfiguration.

Constraints: never create or unload worlds on Folia; never modify a template; fail closed on any
mismatch between a slot's registry entry and its bounds. All messages in en_US.yml and ja_JP.yml.
NEVER commit or run any git command that modifies the repository. End with a summary, risks, and a
"Suggested commits" section (ordered commits with full English Conventional Commits messages and the
exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

## P4. Folia hardening and release preparation

```
Read AGENTS.md and ROADMAP.md. We are finishing v0.2.0, milestone P4: hardening and release prep.

Implement and verify:
1. Re-run the thread-safety audit on all code added since P2. Verify exploit guards, rewards, boss
   bars, mob spawning, kill detection, and disconnect handling on Folia (code review plus the manual
   cases you can specify for me to run).
2. Extend the smoke matrix to (version x platform), including Folia for every version I want to mark
   Supported. Report which combinations pass.
3. Remove the Folia startup guard only if the exit criteria allow it (folia-supported: true is already
   set since v0.1.0; confirm the syntax is still correct in the official docs); otherwise tell me
   what is missing. Verify the exact descriptor syntax in the official docs.
4. Finalize docs/COMPATIBILITY.md, README (per-platform install notes, shared-world setup for Folia),
   docs/TESTING.md (checklist per platform), and CHANGELOG.md for v0.2.0.
5. Prepare (do not publish) the release: version bump to 0.2.0 and a draft of the release notes using the
   template in ROADMAP.md, including the supported (version x platform) matrix.
6. Walk through the "Exit criteria" for v0.2.0 in ROADMAP.md and report which are met, which are not,
   and what I must test manually on real servers.

Do not add features outside v0.2.0. NEVER commit, push, tag, or publish. Provide a final report listing
risks and known limitations, and a "Suggested commits" section (ordered commits with full English
Conventional Commits messages and the exact files for each, including the chore(release) commit message).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

---

# Generic prompts

## Generic prompt: new feature or fix

```
Read AGENTS.md and ROADMAP.md.

Task: <describe the feature or bug>
Target version: <for example v0.3.0>
Platforms and Minecraft versions affected: <Paper / Folia / both; all supported versions or specific ones>
Acceptance criteria:
- <criterion 1>
- <criterion 2>

First, restate the task in your own words and list any questions. Then propose a short plan
(modules and files to touch, tests to add, how it behaves on each affected platform).
Wait for my approval before implementing if the change touches instance creation/deletion, slot clearing,
the run state machine, file formats, module boundaries, or the compat layer.
Follow AGENTS.md: English only in code, i18n for all player-facing text, threading rules in section 5.4.
NEVER commit or run any git command that modifies the repository. Update CHANGELOG.md under [Unreleased].
End with a "Suggested commits" section (ordered commits with full English Conventional Commits
messages and the exact files for each).
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

## Generic prompt: new Minecraft version compatibility update

```
Read AGENTS.md and ROADMAP.md.

Task: add compatibility for Minecraft/Paper <version> (and Folia <version> if it exists).
Steps:
1. Read the official release notes, Paper/Folia changelogs, and API diffs relevant to us. List every
   change that could affect this plugin (API removals, behavior changes, Java requirement, api-version).
2. Check whether the existing compat modules still match; propose a new compat/v<major>_<minor>
   module only if the common API is insufficient.
3. Update the supported range in gradle.properties, the smoke test matrix, and docs/COMPATIBILITY.md.
   Do NOT mark the version Supported; mark it Best-effort until I confirm the smoke tests and the manual
   checklist passed.
4. Update CHANGELOG.md under [Unreleased] and prepare patch release notes.
Wait for my approval of the plan before changing code. NEVER commit or run any git command that modifies
the repository. End with a "Suggested commits" section.
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

## Generic prompt: Folia compatibility audit

```
Read AGENTS.md (sections 5.4 and 8). Audit the current branch for Folia compatibility.
Read-only: do not modify code. Use read-only git commands only.
Check: scheduler usage outside platform-*, blocks/entities/chunks touched from the wrong context,
shared mutable state without thread safety, blocking calls on region threads, use of the Bukkit
scoreboard API, world creation/unload calls on Folia paths, synchronous teleports, static mutable state.
Report findings grouped as: blocking, should fix, nitpick, with file and line for each.
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```

## Generic prompt: code review

```
Read AGENTS.md. Review the current branch against main as a strict reviewer.
Use read-only git commands only (git diff, git log, git status). Never commit.
Check: module boundaries and architecture rules (sections 5.1 and 9), safety rules (section 8),
threading and Folia readiness (section 5.4), fail-closed behavior, i18n (no hard-coded strings,
key parity), tests, compatibility impact (docs/COMPATIBILITY.md), commit message format of existing
commits, scope creep versus ROADMAP.md.
Report findings grouped as: blocking, should fix, nitpick. Do not modify code unless I ask.
Continue without stopping between steps, except where this prompt tells you to wait for my answer or decision. Still propose many small commits (AGENTS.md section 10), never one big commit.
```
