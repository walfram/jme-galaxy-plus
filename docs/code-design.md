# Code design

How the design rules apply in the active modules: `galaxy-core`, `galaxy-battle`, `map-generator`, `hex-grid` and `jme-shared`. It is about design, not formatting.

The rules in short: SOLID, composition first, immutable objects where possible, no getters or setters, no `null`, no static methods. The general rules are in the maintainer's personal `~/.claude/CLAUDE.md`, which is not in this repository. This file holds examples from the code and what is specific to this project.

Places that don't follow the rules yet are listed in [problems.md](problems.md), under "Better organization"; open design questions are there under "Decisions to make".

## Good examples

- **Objects, not data holders:** `ShipGroups.launch()` checks and performs a transition itself, and `ShipGroup` calculates its own speed, attack and defence. Productions call `Planet.manufacture()` instead of doing the calculation with the planet's data.
- **Immutability:** coordinates, sizes, ship types, tech levels, cargo and ship group states are records. Only things that change during the game have state, such as `Planet`, `Race` and `ShipGroups`.
- **No null:** `Planet.owner()` is an `Optional`, a ship group without cargo holds `EmptyCargo`, and looking up an unknown race, planet or ship type throws an exception that names it.
- **Liskov substitution:** `Cargo.combinedWith()` returns an empty `Optional` for a different kind of cargo, so every kind keeps the same promise and none throws. `ShipGroup.load()` decides what to do about it.
- **Single responsibility:** each order, phase and production is its own small class. `BattleGenerator` only connects the steps of a battle: `BattleRaces`, `InvolvedRaces`, `BattleRounds` and `BattleOutcome`.
- **Open/closed:** a new `FleetKind` or `Phase` is a new class added to one list. `Cargo` is `sealed`, so a `switch` over its kinds needs no `default`.
- **Interface segregation:** `Order`, `Phase`, `Industry`, `Population` and `Weighted` have one method each.
- **Dependency inversion:** `StandardTurn` can be given its phases, `ClassicGeneratedPlanets` its planet distribution, and `ShipGroupBuildProduction` gets only the ship groups, not the whole game.
- **Composition:** `CappedPopulation` wraps a population to add the planet's size as a limit. Outside `jme-shared`, no class extends another.
- **Static methods:** only named factories such as `MapConfig.load()` are fine.

## Specific to this project

- **`GameContext` hides nothing:** it is a record that keeps the races, planets, ship groups and productions together. Each of those guards its own rules, so an interface in front of them would only repeat them. Reading a saved game is separate, in `JsonGameContext`.
- **Real objects in tests:** build a real `Planet`, `Race` or `GameContext` rather than a mock; `Fixtures` has ready-made ones. A mocked planet has no owner, so it can't show that an order forgot to check it.
- **Rules don't depend on the UI:** `galaxy-core` and `galaxy-battle` must not depend on `jme-shared`.
- **jMonkeyEngine:** inheritance is fine where the engine expects a subclass.
- **Random numbers in battles:** battles must use them in the same order as OpenGS, so results can be compared. This explains some details in `Hunter`, `BattleShips` and `ArmedFirst` that look unnecessary. `BattleRegressionTest` fails if the order changes.
