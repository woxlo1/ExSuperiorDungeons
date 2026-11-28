# 0002. Minecraft version floor is 1.18.2

- Status: Proposed (replaces the provisional 1.17 floor)
- Date: 2026-11-28
- Scope: supported range, build, descriptor

## Context

The owner provisionally approved floor `1.17` on condition that the bundled
Adventure and MiniMessage versions be verified across the whole intended range.
The plugin architecture requires MiniMessage in `core.i18n` and expects Paper
to provide it at runtime, without shading or relocating Adventure (relocation
would break `Component` type identity with the Paper API).

Evidence (accessed 2026-11-28):

| Paper version | Adventure BOM in `paper-api` POM | `adventure-text-minimessage` in POM |
| --- | --- | --- |
| 1.17.1 | 4.9.3 | absent |
| 1.18.2 | 4.11.0 | present |
| 1.19.4 | 4.13.1 | present |
| 1.20.4 | 4.16.0 | present |
| 1.21.11 | 4.26.1 | present |
| 26.3.build.263-stable | 5.2.0 | present |

Primary sources:

- `paper-api` POMs under
  `https://repo.papermc.io/repository/maven-public/io/papermc/paper/paper-api/`.
  Snapshot build numbers were resolved from each version's `maven-metadata.xml`.
- PaperMC/Paper issue #7520 states: "Since Paper 1.18.2 will include Adventure
  4.10.0, MiniMessage will now also be included in Paper." The issue was
  accepted and closed as completed.
- PaperMC docs, Component API introduction: "Paper and Velocity include the
  MiniMessage library".
- PaperMC docs, Adventure migration: Adventure 5.2.0 restores binary
  compatibility with code compiled against 4.x.

Paper 1.17.1 therefore does not satisfy the API-availability criterion in
`AGENTS.md` section 3. Shading MiniMessage alone is not a fix: the shaded
`Component` classes would not be the same types as Paper's, and relocating
them would break every Paper API signature that accepts a `Component`.

## Decision

Raise the floor from the provisional `1.17` to `1.18.2`:

- `gradle.properties`: `minecraft.floor=1.18.2`, `java.baseline=17`.
- `plugin.yml`: `api-version: 1.18`.
- Compile `core`, `platform`, `platform-paper`, and `plugin` against
  `io.papermc.paper:paper-api:1.18.2-R0.1-SNAPSHOT` with `compileOnly`, plus
  Adventure/MiniMessage 4.11.0 in `core.i18n`.
- Use the Paper-bundled MiniMessage at runtime. Do not shade or relocate
  Adventure or MiniMessage.
- Paper 1.17.x and 1.18.1 are `Unsupported`.
- Keep the initial single-version development target at Paper 1.20.4.
- The newest bound stays Paper 26.3 stable (Java 25). Java 21/25 are not
  available locally: v0.1.0 builds require only Java 17, and the later
  multi-version smoke matrix will use Gradle toolchain auto-download or
  CI-only JDKs. This remains a proposal until v0.2.0.

Adventure 5.2.0's restored 4.x binary compatibility is the basis for expecting
one jar to span 1.18.2 through 26.3. This expectation is not yet verified by a
running server and must be checked in the v0.2.0 smoke matrix.

## Consequences

- Java 17 is the bytecode baseline; records and sealed types are available.
- The 1.18.2 floor is below the first Folia release (1.19.4), so no extra
  Folia compatibility constraint is introduced.
- No `compat-*` module is needed for v0.1.0.
- Server owners on 1.17.x cannot use the plugin; this must be documented in
  `docs/COMPATIBILITY.md` and the release notes.
