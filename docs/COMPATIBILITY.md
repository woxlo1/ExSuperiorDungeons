# Compatibility matrix

This matrix describes the **declared** range. A pair is called `Supported`
only after its CI smoke test and the manual checklist in `docs/TESTING.md`
have passed; nothing in this table is `Supported` yet.

Declared range (from `gradle.properties`):

- Floor: Paper 1.18.2 (ADR 0002). Earlier versions are `Unsupported`.
- Newest stable: Paper 26.3.
- Bytecode baseline: Java 17.
- Initial development and manual-testing target: Paper 1.20.4.

| Minecraft | Java required | Paper | Folia | Status |
| --- | --- | --- | --- | --- |
| 1.17 / 1.17.1 | 16 | No bundled MiniMessage | - | Unsupported (floor raised, ADR 0002) |
| 1.18.2 | 17 | Planned | - | Not smoke-tested |
| 1.19.4 | 17 | Planned | First Folia release; v0.2.0 | Not smoke-tested |
| 1.20.4 | 21 | Planned | Planned in v0.2.0 | Initial dev target; not smoke-tested |
| 1.21.11 | 21 | Planned | Planned in v0.2.0 | Not smoke-tested |
| 26.3 | 25 | Planned | Planned in v0.2.0 | Not smoke-tested |

Paper forks such as Purpur are best-effort. Spigot and CraftBukkit-only
servers are not supported.

Folia is present in `plugin.yml` as `folia-supported: true` from v0.1.0 so the
descriptor never changes. The platform guard disables the plugin on Folia
until v0.2.0; see `ROADMAP.md`.

## M1 implementation notes

M1 adds a Paper `WorldCopyProvider` that copies a template world asynchronously,
loads it on the global thread, unloads it before cleanup, and sweeps leftover
`sdng_` directories on startup. All of that compiles against the Paper 1.18.2
API, but no running server has exercised it.

The equivalent Folia behavior is **unverified**. `InstanceHandle` deliberately
stores a world name, origin and bounds instead of a Bukkit `World` reference so
a future Folia slot provider can reuse the contract. That is a design choice,
not evidence that the provider works on Folia. The plugin still disables itself
on Folia in v0.1.0.

API-signature evidence was recorded on 2026-11-28 from the official Paper
1.18.2 Javadoc for `Entity#teleportAsync(Location)`, `World#setAutoSave(boolean)`,
`World#getWorldFolder()`, `Bukkit#createWorld(WorldCreator)`,
`Bukkit#unloadWorld(World, boolean)`, `Bukkit#getWorld(String)`,
`Bukkit#getWorldContainer()`, `WorldCreator(String)` and
`WorldCreator#createWorld()`. See `docs/TESTING.md` for the source URLs.

Open verification items:

- Latest-server descriptor load warnings/errors (1.20.4 and 26.3 smoke tests).
- Adventure 4.x-compiled code running against Adventure 5.2.0 on Paper 26.3.
- Toolchain acquisition for Java 21/25 in CI and for local multi-version
  smoke tests.
- Paper runtime evidence for world copy, teleport, teardown and startup sweep.
- Folia slot-provider behavior, which is out of scope until v0.2.0.

No running server, CI smoke test, or browser has verified any row above.
