# ExSuperiorDungeons

Instanced dungeon plugin for Paper-based Minecraft servers. Parties enter a
private copy of a dungeon template, clear stages, defeat a boss, and receive
rewards.

**Status: pre-release.** Version `0.1.0` is in development; nothing is released
yet. See `ROADMAP.md` for scope and `docs/COMPATIBILITY.md` for the declared
version matrix.

## Supported platforms and versions

- Paper 1.18.2 through 26.3 (declared range, not yet smoke-tested).
- Java 17 bytecode baseline. The server itself needs the Java version required
  by its Minecraft version (Java 21 for 1.20.4/1.21.x, Java 25 for 26.x).
- Folia and other platforms are detected and refused in v0.1.0.
  `plugin.yml` already sets `folia-supported: true` so the descriptor never
  changes; the startup guard is what keeps the plugin disabled there.
- Spigot/CraftBukkit-only servers are not supported.

The floor was raised from the provisional 1.17 to 1.18.2 because Paper 1.17.1
does not bundle MiniMessage; see `docs/adr/0002-version-floor.md`.

## Install

1. Build the jar (see below) or download a released jar once one exists.
2. Copy it to the server's `plugins/` directory.
3. Start the server once to generate `plugins/ExSuperiorDungeons/config.yml`.
4. Run `/sdungeon help` or `/sdng help`.

No dungeon template is included yet in this scaffold; example content arrives
with the instance milestones.

## Build

Requires JDK 17. The Gradle wrapper downloads Gradle 8.10.2 automatically.

```
./gradlew build
```

On Windows: `gradlew.bat build`.

`build` compiles every module, runs unit tests and the ArchUnit module-boundary
tests, and produces the plugin jar in `plugin/build/libs/`.

## License

MIT. See `LICENSE`.
