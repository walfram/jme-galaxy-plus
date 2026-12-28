# Code design

How the design rules apply in the active modules: `galaxy-core`, `galaxy-battle`, `map-generator`, `hex-grid`, `jme-shared` and `full-game-test`. It is about design, not formatting.

The rules in short: SOLID, composition first, immutable objects where possible, no getters or setters, no `null`, no static methods. The general rules are in the maintainer's personal `~/.claude/CLAUDE.md`, which is not in this repository. This file holds examples from the code and what is specific to this project.

Open design questions are listed in [problems.md](problems.md), under "Decisions to make". If you find code that doesn't follow the rules, add it there too.

## Good examples

- **Objects, not data holders:** `ShipGroups.launch()` checks and performs a transition itself, and `ShipGroup` calculates its own speed, attack and defence. Productions call `Planet.manufacture()` instead of doing the calculation with the planet's data.
- **Immutability:** coordinates, sizes, ship types, tech levels, cargo and ship group states are records. Only things that change during the game have state, such as `Planet`, `Race` and `ShipGroups`.
- **No null:** `Planet.owner()` is an `Optional`, a ship group without cargo holds `EmptyCargo`, and looking up an unknown race, planet or ship type throws an exception that names it.
- **Liskov substitution:** `Cargo.combinedWith()` returns an empty `Optional` for a different kind of cargo, so every kind keeps the same promise and none throws. `ShipGroup.load()` decides what to do about it.
- **Single responsibility:** each order, phase and production is its own small class. `BattleGenerator` only connects the steps of a battle: `BattleRaces`, `InvolvedRaces`, `BattleRounds` and `BattleOutcome`.
- **Open/closed:** a new `FleetKind` or `Phase` is a new class added to one list. `Cargo` is `sealed`, so a `switch` over its kinds needs no `default`.
- **Interface segregation:** `Phase`, `Industry`, `Population` and `Weighted` have one method each, and `Order` has two.
- **Dependency inversion:** `StandardTurn` can be given its phases, `ClassicGeneratedPlanets` its planet distribution, and `ShipGroupBuildProduction` gets only the ship groups, not the whole game.
- **Composition:** `CappedPopulation` wraps a population to add the planet's size as a limit. Outside `jme-shared` and `galaxy-app`, no class extends another.
- **Static methods:** only named factories such as `MapConfig.load()` are fine.

## Specific to this project

- **`GameContext` hides nothing:** it is a record that keeps all parts of a game together, such as the map, races, planets, ship groups and cargo routes. Each of those guards its own rules, so an interface in front of them would only repeat them. Its one action is `give`, the single place where a player's order enters the game. Reading a saved game is separate, in `JsonGameContext`.
- **A turn changes the game in place:** `Phase.execute(GameContext)` returns nothing, and orders and productions change the existing objects too, as in OpenGS. Small values such as `TechLevels` and `Materials` stay immutable. A phase that fails halfway leaves the state half changed, so save the game before each turn.
- **Domain classes read and write their own JSON:** the rules are tied to Jackson, and that is accepted.
  - Loading uses `JsonNode` constructors, with separate readers such as `JsonShipGroups` where parsing needs lookups or a choice of type.
  - Saving uses a `void serializeTo(ObjectNode target)` method on each object, so private state can be saved without getters. There is no shared `Serializable` interface; interfaces such as `Production` and `ShipGroupState` declare the method themselves.
  - Loading is strict: read numbers with `JsonNumber`, and lists and objects with `JsonChildren`, because Jackson quietly turns a wrong value into 0 or nothing. A field that older saves lack stays optional. An object checks its values in its constructor, never in a method that someone must remember to call afterwards: `ValidAmount` and `ValidVotes` throw when created with a wrong value, and the constructors of `Materials` and `Races` use them.
  - Small values read and write their own key: `new Size(planetJson)` reads `size` and `serializeTo` puts it back. `Materials` is the exception: `Planet` reads and writes its `materials`, because `Materials.serializeTo` writes a ship group's cargo. `CappedPopulation` and `CappedIndustry` write the keys that `PopulationOf` and `IndustryOf` read.
- **Real objects in tests:** build a real `Planet`, `Race` or `GameContext` rather than a mock; `Fixtures` has ready-made ones. A mocked planet has no owner, so it can't show that an order forgot to check it.
- **Rules don't depend on the UI:** `galaxy-core` and `galaxy-battle` must not depend on `jme-shared`.
- **jMonkeyEngine:** inheritance is fine where the engine expects a subclass.
- **Random numbers in battles:** battles must use them in the same order as OpenGS, so results can be compared. This explains some details in `Hunter`, `BattleShips` and `ArmedFirst` that look unnecessary. `BattleRegressionTest` fails if the order changes.
