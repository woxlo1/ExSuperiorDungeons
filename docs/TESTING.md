# Testing

## Automated

From the repository root:

```
./gradlew build
```

This compiles all modules with the Java 17 baseline, runs JUnit tests and the
ArchUnit module-boundary tests. No server is required.

Current automated coverage:

- `core/run`: every allowed and forbidden state transition, concurrent
  transition attempts, lives, timer, reconnect grace and cleanup guarantees.
- `core/party`: join-code format and collision retry, party size limits,
  leader transfer and the ready gate.
- `core/i18n`: locale resolution, prefix behavior, placeholders, fail-closed
  missing keys.
- `core/dungeon`: versioned parsing, actionable findings, relative spawn
  validation and rejection of absolute-coordinate markers.
- `core/safety`: generated-instance names, safe user segments, direct-child
  containment and symlink rejection.
- `core/files`: template copying, nested content, partial-copy cleanup and
  deletion limited to generated instances.
- `platform/instance`: server-free provider contract for distinct handles,
  relative coordinates, repeatable teardown and a callable sweep.
- `platform/detect`: Paper detection when the Folia marker is absent.
- `plugin/dungeon`: YAML-to-parser loading, malformed YAML findings and unsafe
  file-name rejection.
- `plugin/game`: pure boss-bar remaining-time formatting.
- `plugin/i18n`: key parity between code, `en_US.yml` and `ja_JP.yml`, plus
  runtime flattening of dotted keys into the shape `MessageService` looks up.
  The help test renders the real catalogs, checks that required arguments are
  visible after MiniMessage parsing, and checks that the admin section is
  absent when its component placeholder is empty.
- `plugin/arch`: module dependency rules.

The provider contract tests use an in-memory implementation. They do **not**
exercise Paper world creation, teleport, or a running server.

## Manual checklist (partially run)

Platform: Paper 1.20.4

Setup: put a real world folder named `template_world` in the server world
container (it must contain `level.dat`) and create
`plugins/ExSuperiorDungeons/dungeons/example.yml` with `schema-version: 1`,
`id: example`, `display-name`, `template: template_world`, and a relative
`spawn` block containing only `x`, `y`, `z`, `yaw` and `pitch`. M2 also accepts
optional `party.min-size`, `party.max-size`, `run.lives` and
`run.time-limit-seconds` sections under the same schema version; omitting them
keeps the previous behavior.

### Paper 1.20.4 owner evidence (2026-11-28)

Server: Paper `git-Paper-464` / 1.20.4. The owner ran the commands as an admin.

- `admin validate` reported `[ExSD] Validated 1 dungeon file(s): no errors.`
- `admin test-instance example` at 15:23:59 created `sdng_example_81aaa2ce`.
  Paper logged `Preparing start region for dimension minecraft:sdng_example_81aaa2ce`
  and `Time elapsed: 29 ms`.
- At 15:24:59 Paper logged `Waiting 60s for chunk system to halt for world
  'sdng_example_81aaa2ce'`, followed by `Halted chunk system for world
  'sdng_example_81aaa2ce'`. The owner confirmed the player returned after one
  minute.
- An earlier run at 15:20:09 failed with a duplicate-world error caused by
  copying `uid.dat`; after the fix, the 15:23:59 run had no such error.
- The owner confirmed the generated folder was gone after teardown. The
  attached screenshots could not be inspected by this agent; the confirmation
  is owner-reported, not independently verified here.

- [ ] Fresh install: plugin enables with no warning or error in the log.
- [ ] `/sdungeon help`, `/sdng help`, `/sdungeon version`, and an unknown
      subcommand print the localized lines.
- [ ] On a plain server, `/sdungeon admin validate all` and
      `/sdungeon admin test-instance example` are refused with the localized
      permission message.
- [ ] With `exsuperiordungeons.admin`, `admin validate all`, `admin validate
      example`, and `admin validate example.yml` report no errors. One
      `admin validate` run reported no errors; the three argument forms are
      not individually confirmed.
- [ ] A malformed dungeon file and a dungeon with `spawn.world` print the
      localized file, key path and machine code.
- [ ] `admin test-instance example` teleports the player to the dungeon's
      relative spawn and reports the generated world name. Owner confirmed
      creation and a one-minute return; the chat line was not pasted.
- [x] After one minute the player is returned to the previous location, the
      generated `sdng_` world is unloaded, and its folder is gone. Owner
      confirmed return and folder removal; Paper logged the unload halt.
- [ ] Disconnecting before the timer still leaves no `sdng_` folder after
      restart.
- [ ] Killing the server during a test instance and restarting removes the
      leftover `sdng_` folder on startup sweep.
- [ ] An ordinary `world` folder and a symlink named `sdng_link` are never
      deleted.
- [ ] Plugin disables cleanly with a clear message on a Folia server.

Platform: Paper 26.3

- [ ] Plugin loads with `api-version: 1.18` and `folia-supported: true` without
      descriptor warnings or errors.
- [ ] Chat output renders correctly with Adventure 5.2.0.

## M2 manual checklist (all NOT RUN)

Parties and run lifecycle have build and server-free test evidence only. The
2026-11-29 owner run below found runtime defects; the 2026-11-29 fixes have
not been re-exercised on a running Paper server.

- [ ] `/sdungeon open example` creates a party, prints a six-character code,
      and `/sdungeon party info` shows leader, size and ready count.
- [ ] `/sdungeon join <code>` joins a second player; a third join is refused
      when `party.max-size` is 2.
- [ ] `/sdungeon ready` by every member prints the all-ready line; the leader
      can start only after the ready gate passes.
- [ ] `/sdungeon party cancel` by a non-leader is refused; the leader's cancel
      disbands the waiting party before the timeout.
- [ ] The ready-check timeout disbands an idle party after
      `party.ready-timeout-seconds`.
- [ ] `/sdungeon start` creates one generated world, teleports all ready
      members to the relative spawn, and shows a localized Adventure boss bar.
- [ ] A member death spends one team life; the last life moves the run to
      `FAILED`, clears mobs/drops/projectiles, returns players and removes the
      generated world.
- [ ] The time limit expires the run, shows the failure message and removes the
      generated world.
- [ ] The leader leaves while the party is waiting; leadership transfers to
      the earliest remaining member.
- [ ] `/sdungeon leave` before start removes only the leaving member; during a
      run it returns that player to the saved location.
- [ ] `/sdungeon exit` returns a run member and leaves the remaining party
      active.
- [ ] A disconnect reconnects inside `run.reconnect-grace-seconds` and returns
      to the instance; after the grace period the player is treated as left.
- [ ] All players disconnect; cleanup still runs and no `sdng_` folder remains.
- [ ] The server stops mid-run; the startup sweep removes the leftover `sdng_`
      folder after restart.
- [ ] Console/player permission denials use the localized `command.no-permission`
      line and no run or party is created.

### Paper 1.20.4 owner evidence (2026-11-29, pre-fix)

The owner reported that `/sdng start` created a generated world but a member
death respawned in the overworld, team lives did not decrease, the boss bar did
not decrease, and the `sdng_` folder was still present after more than one
minute. The owner used two `/kill` commands and no `/sdungeon exit`.

Code inspection explains these observations: `GameService.start()` created the
run in `OPEN` but never called `DungeonRun.start()`, so `loseLives()`,
`expireTimeout()` and `remaining()` could not advance. Cleanup therefore only
ran through an explicit exit or a creation failure. Two deaths are also not
enough to fail a default dungeon (`run.lives` defaults to 3). This evidence is
from the broken build; none of the fixes below has been re-verified on a server.

## Known issues found by static review (2026-11-29, NOT FIXED)

These findings are based on code inspection only. No Paper or Folia server,
integration test, or E2E run exercised them.

- `WorldCopyProvider.sweep()` has no in-flight registry shared with
  `create()`, so a startup sweep can delete a directory that is still being
  copied or has just been loaded.
- `loadWorld()` ignores the boolean result of `Bukkit.unloadWorld()` and then
  deletes the copied directory, which can remove files from a still-loaded
  world.
- `loadWorld()` calls `Path.toRealPath()` on Paper's global thread, violating
  the no-file-I/O-on-server-thread rule.
- `DungeonParser` narrows YAML numbers with `intValue()`/`longValue()`, so
  fractional or oversized `schema-version` and run-limit values can be
  silently accepted instead of rejected.
- A non-string YAML map key in `spawn`, `party` or `run` throws
  `ClassCastException` instead of returning an actionable validation error.
- Root tab completion still offers game subcommands to players without their
  specific permissions, although `admin` is now filtered.
- `/sdungeon ready` cannot clear readiness even though the permission
  description says "toggling".

## API evidence for M1

The Paper 1.18.2 signatures used by M1 were checked against the official Javadoc
on 2026-11-28:

- `Entity#teleportAsync(Location)` returns `CompletableFuture<Boolean>`.
- `World#setAutoSave(boolean)`, `World#getWorldFolder()`.
- `Bukkit#createWorld(WorldCreator)`, `Bukkit#unloadWorld(World, boolean)`,
  `Bukkit#getWorld(String)`, `Bukkit#getWorldContainer()`.
- `WorldCreator(String)` and `WorldCreator#createWorld()`.

Sources:

- https://jd.papermc.io/paper/1.18.2/org/bukkit/entity/Entity.html
- https://jd.papermc.io/paper/1.18.2/org/bukkit/World.html
- https://jd.papermc.io/paper/1.18.2/org/bukkit/Bukkit.html
- https://jd.papermc.io/paper/1.18.2/org/bukkit/WorldCreator.html

Signature evidence is complete for the listed 1.18.2 APIs. Runtime behavior on
Paper 1.20.4 is partially verified above: validation, one generated world,
player return, unload halt and folder removal. Startup sweep, disconnect/crash
cleanup, permission denial, malformed-dungeon output, Paper 1.18.2/26.3, and
all Folia behavior remain `NOT RUN`.

## API evidence for M2

The Adventure 4.11.0 signatures used by the M2 boss bar were checked against
the official Javadoc on 2026-11-28:

- `BossBar.bossBar(Component, float, BossBar.Color, BossBar.Overlay)`.
- `BossBar.Color.BLUE`; `BossBar.Overlay.NOTCHED_10` (the 4.11.0 enum name).
- `BossBar#name(Component)` and `BossBar#progress(float)`.
- `Audience#showBossBar(BossBar)` and `Audience#hideBossBar(BossBar)`.

The respawn routing added after the 2026-11-29 owner report uses these Paper
1.18.2 signatures, checked against the official Javadoc on 2026-11-29:

- `PlayerRespawnEvent#setRespawnLocation(Location)`.
- `Entity#isDead()`.

Sources:

- https://jd.advntr.dev/api/4.11.0/net/kyori/adventure/bossbar/BossBar.html
- https://jd.advntr.dev/api/4.11.0/net/kyori/adventure/bossbar/BossBar.Color.html
- https://jd.advntr.dev/api/4.11.0/net/kyori/adventure/bossbar/BossBar.Overlay.html
- https://jd.advntr.dev/api/4.11.0/net/kyori/adventure/audience/Audience.html
- https://jd.papermc.io/paper/1.18.2/org/bukkit/event/player/PlayerRespawnEvent.html
- https://jd.papermc.io/paper/1.18.2/org/bukkit/entity/Entity.html

Signature evidence is complete; no boss bar or respawn override was rendered on
a running server after these fixes.

## Command help format references (2026-11-29)

Observed in official documentation and source:

- EssentialsX stores usage and description separately per command
  (`...CommandUsage` / `...CommandDescription`) and renders
  `helpLine=<primary>/{0}<reset>: {1}`. Required arguments use `<arg>` and
  optional arguments use `[arg]`.
- LuckPerms lists only commands the sender can use, groups commands by purpose,
  and documents `[optional]` and `<required>` argument notation.
- Adventure MiniMessage documents escaping a literal `<` with a leading
  backslash in plain text. `Placeholder.component(String, ComponentLike)`
  inserts an auto-closing component and is available since 4.10.0.

DeployMC-style bullet sections were not adopted here; this repository uses
grouped headings, one command per line, `/sdungeon <command>` usage followed by
a short description, and a permission-gated admin section.

Sources:

- https://essentialsx.net/commands
- https://github.com/EssentialsX/Essentials/blob/2.x/Essentials/src/main/resources/messages.properties
- https://luckperms.net/wiki/Command-Usage
- https://github.com/LuckPerms/LuckPerms/wiki/Command-Usage%3A-General
- https://docs.papermc.io/adventure/minimessage/format/
- https://jd.advntr.dev/text-minimessage/4.11.0/net/kyori/adventure/text/minimessage/tag/resolver/Placeholder.html

Local evidence: `.\gradlew.bat build --console=plain` reported
`BUILD SUCCESSFUL in 20s` after the help change, and `git diff --check` produced
no whitespace errors. The help output was rendered through the real catalogs in
`CatalogLoaderTest`; no player, console, browser, E2E run, or in-game command
viewed it. Japanese wording is an AI-assisted draft requiring owner review.

Later milestones add stages, rewards, reload and exploit guards. This file
must be extended when those features arrive.
