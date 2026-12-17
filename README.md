# jme-galaxy-plus

A Java 21 reimplementation of **Galaxy Plus**, the turn-based space strategy game, intended to have a 3D interface built on [jMonkeyEngine](https://jmonkeyengine.org/). The rules follow [Open Galaxy Server (OpenGS)](https://sourceforge.net/projects/opengs/).

The project is currently a **game-rules library with tests, not a playable game**: the active modules have no `main` class or user interface. Turns don't do anything yet; see [docs/problems.md](docs/problems.md) for what is missing and what comes next.

## Modules

| Module | Purpose |
|---|---|
| `galaxy-core` | Game model and rules: planets, races, ship groups, cargo, production, orders, turn phases, loading state from JSON |
| `galaxy-battle` | Battle simulation between fleets; uses `galaxy-core` |
| `map-generator` | Generates a galaxy from race count, planets per race and seed; uses `galaxy-core` and `hex-grid` |
| `hex-grid` | Hexagonal grid maths, used to space planets apart |
| `shared` | jMonkeyEngine helpers (meshes, materials, cursor picking, debug grid) and UI images; not used by the other modules yet |

### How `galaxy-core` fits together

- **`GameContext`** holds the whole game state: races, planets, ship groups and productions. `GameContextOf` builds it from JSON.
- **`Order`** is a player action applied to the context, such as `SendShipGroup` or `StartProduction`.
- **`Phase`** is one step of turn processing. `StandardTurn` lists them in order.
- **`Production`** is what a planet is working on: capital, materials, technology or ships.

## Build and test

You need JDK 21. With `JAVA_HOME` pointing to it:

```
./gradlew build
./gradlew test
```

`build.sh` and `test.sh` do the same, but set `JAVA_HOME` to a path on the author's machine. CI runs the build on pushes and pull requests to `master`.

Library versions are in [gradle/libs.versions.toml](gradle/libs.versions.toml).

## Other folders

- **`docs/`**: the [problem list](docs/problems.md), an [overview of the OpenGS code](docs/opengs-overview.md), and design notes on [orders and phases](docs/context.md), [production](docs/production.md), [ship groups](docs/ship-group.md), [ship types](docs/ship-type.md) and [combat](docs/combat.md).
- **`examples/`**: a sample config and a sample galaxy in JSON.
- **`v01/` to `v05/`**: archived earlier designs, not part of the build.

## History

The project started in October 2025 as a jMonkeyEngine prototype and has been redesigned several times. The current `galaxy-core` was started in September 2026.

| Folder | Archived | Contents |
|---|---|---|
| `v01/` | July 2026 | The first generation: jMonkeyEngine apps, generator tools, a bot and several domain models |
| `v02/` | August 2026 | `galaxy-core` with serialized game state, orders, phases and a generator app |
| `v03/` | September 2026 | `galaxy-domain`, a simpler object model |
| `v04/` | September 2026 | `galaxy-alternative`, based on interfaces, decorators and JSON-backed objects |
| `v05/` | September 2026 | A small prototype of ship group state handling |

`v01/` is the place to look for UI code to reuse: `v01/dev-tools` (`GalaxyUiV2Main`) and `v01/galaxy-app` (`GalaxyDevMain`).
