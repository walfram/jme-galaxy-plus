# CLAUDE.md

Java 21 reimplementation of the turn-based game Galaxy Plus. See [README.md](README.md) for the modules and how they fit together.

## Game rules

- **The OpenGS code is the source of truth for rules and formulas.** It is not in this repository; it is expected next to it, in `../opengs-code-r849-trunk`. Start from [docs/opengs-overview.md](docs/opengs-overview.md).
- Check a rule or formula against OpenGS before implementing or changing it. If the code should differ from OpenGS on purpose, say so in `docs/problems.md`.
- Other sources (wiki, manuals, textbook) are background only. Some describe other Galaxy versions.

## Build and test

- `./gradlew test` runs all tests; `./gradlew :galaxy-core:test` runs one module. Needs JDK 21 or newer in `JAVA_HOME`. Compiler warnings fail the build.

## Code

- Active modules: `galaxy-app`, `galaxy-core`, `galaxy-battle`, `galaxy-players`, `map-generator`, `hex-grid`, `jme-shared`, `ship-designer`, and `full-game-test`, which holds only tests.
- `stash/` holds earlier designs, `v01/` to `v05/`, kept for historical reasons. Read them for reference, but don't change them.
- Fixed numbers of the rules belong in `GalaxyConstants`.
- Keep the rules free of UI code: `galaxy-core` and `galaxy-battle` must not depend on `jme-shared`.
- Battle rules belong in `galaxy-core` (`galaxy.battle`). `galaxy-battle` holds only the battle simulator app and its fleets; `galaxy-core` must not depend on it, not even in tests.
- When writing or changing code, follow these rules: SOLID, composition first, no getters or setters, no `null`, no static methods. See [docs/code-design.md](docs/code-design.md) for examples, project-specific exceptions and how UI code is written.

## Problem list

- [docs/problems.md](docs/problems.md) holds known bugs, missing pieces, open decisions and the suggested order of work. Read the relevant section before working on an area.
- When you fix an item, tick it off in the same change. Add new problems you find, marked **confirmed** or **from reading**.
- Items under "Decisions to make" are the maintainer's to decide. Ask before implementing one.
