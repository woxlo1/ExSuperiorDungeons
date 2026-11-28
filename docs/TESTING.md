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
- `plugin/i18n`: key parity between code, `en_US.yml` and `ja_JP.yml`, plus
  runtime flattening of dotted keys into the shape `MessageService` looks up.
- `plugin/arch`: module dependency rules.

The provider contract tests use an in-memory implementation. They do **not**
exercise Paper world creation, teleport, or a running server.

## Manual checklist (not yet run)

Platform: Paper 1.20.4

Setup: put a real world folder named `template_world` in the server world
container (it must contain `level.dat`) and create
`plugins/ExSuperiorDungeons/dungeons/example.yml` with `schema-version: 1`,
`id: example`, `display-name`, `template: template_world`, and a relative
`spawn` block containing only `x`, `y`, `z`, `yaw` and `pitch`.

- [ ] Fresh install: plugin enables with no warning or error in the log.
- [ ] `/sdungeon help`, `/sdng help`, `/sdungeon version`, and an unknown
      subcommand print the localized lines.
- [ ] On a plain server, `/sdungeon admin validate all` and
      `/sdungeon admin test-instance example` are refused with the localized
      permission message.
- [ ] With `exsuperiordungeons.admin`, `admin validate all`, `admin validate
      example`, and `admin validate example.yml` report no errors.
- [ ] A malformed dungeon file and a dungeon with `spawn.world` print the
      localized file, key path and machine code.
- [ ] `admin test-instance example` teleports the player to the dungeon's
      relative spawn and reports the generated world name.
- [ ] After one minute the player is returned to the previous location, the
      generated `sdng_` world is unloaded, and its folder is gone.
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

This is signature evidence only. Runtime behavior on Paper and Folia has not
been smoke-tested. In particular, generated-world creation, teleport timing,
and startup sweep against a real Paper server remain `NOT RUN`.

Later milestones add parties, stages, rewards, reload and exploit guards. This
file must be extended when those features arrive.
