# Code design

How the design rules apply in the active modules: `galaxy-core`, `galaxy-battle`, `map-generator`, `hex-grid` and `shared`. It is about design, not formatting.

The rules in short: SOLID, composition first, immutable objects where possible, no getters or setters, no `null`, no static methods. The general rules are in the maintainer's personal `~/.claude/CLAUDE.md`, which is not in this repository. This file holds examples from the code and what is specific to this project.

Places that don't follow the rules yet are listed in [problems.md](problems.md), under "Better organization"; open design questions are there under "Decisions to make".

## Good examples

- **Objects, not data holders:** `ShipGroups.launch()` checks and performs a transition itself, and `ShipGroup` calculates its own speed, attack and defence. Productions call `Planet.manufacture()` instead of doing the calculation with the planet's data.
- **Immutability:** coordinates, sizes, ship types, tech levels, cargo and ship group states are records. Only things that change during the game have state, such as `Planet`, `Race` and `ShipGroups`.
- **No null:** `Planet.owner()` is an `Optional`, a ship group without cargo holds `EmptyCargo`, and looking up an unknown race, planet or ship type throws an exception that names it.
- **Single responsibility:** each order, phase and production is its own small class. `BattleGenerator` only connects the steps of a battle: `BattleRaces`, `InvolvedRaces`, `BattleRounds` and `BattleOutcome`.
- **Open/closed:** a new `FleetKind` or `Phase` is a new class added to one list. `Cargo` is `sealed`, so a `switch` over its kinds needs no `default`.
- **Interface segregation:** `Order`, `Phase`, `Industry`, `Population` and `Weighted` have one method each.
- **Dependency inversion:** `StandardTurn` can be given its phases.
- **Composition:** `CappedPopulation` wraps a population to add the planet's size as a limit. Outside `shared`, no class extends another.
- **Static methods:** only named factories such as `MapConfig.load()` are fine.

## Specific to this project

- **Rules don't depend on the UI:** `galaxy-core` and `galaxy-battle` must not depend on `shared`.
- **jMonkeyEngine:** inheritance is fine where the engine expects a subclass.
- **Random numbers in battles:** battles must use them in the same order as OpenGS, so results can be compared. This explains some details in `Hunter`, `BattleShips` and `ArmedFirst` that look unnecessary. `BattleRegressionTest` fails if the order changes.
