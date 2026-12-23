# Problem list

Started as a review of the active modules at commit `b0c9de1` (2026-12-04). Last checked against the code at `9ca3309` (2026-12-17). For what the project contains, see the [README](../README.md).

Tick items off as they are fixed. Each problem is marked with how it was found:

- **confirmed**: reproduced by running the code, or shown by a saved failing test
- **from reading**: seen in the code, not reproduced

**Summary:** the design is good and worth keeping. The main problem is that the model has been redesigned several times, but no complete turn has ever run. Connecting the pieces should come before any further redesign.

## What is good

- **Clear structure:** orders, phases, productions and game context are easy to follow, and much smaller than the OpenGS `Galaxy` and `Race` classes.
- **Ship group states:** `InOrbit`, `Launched` and `InHyperspace` as records, with checked transitions in `ShipGroups`.
- **Faithful formulas:** capital, materials, ship building and effort match OpenGS.
- **No UI dependency in the rules**, which makes them easy to test.

## Bugs

### Map generator

Distances come from the Galaxy wiki, as noted by the maintainer: homeworlds at least 30 apart, daughter worlds 5 to 10 from their homeworld, and the distances per planet type in [ClassicPlanetDistribution](../map-generator/src/main/java/generator/classic/ClassicPlanetDistribution.java). OpenGS reads these from settings, and its copy has no values for them. Its `mapgen.properties` only sets `Planets.Distance.Min=20`, which would rule out such daughter worlds. As in OpenGS, a new planet keeps its own type's distance from every planet already placed.

- [x] **Planets aren't spread out** (confirmed). [HexCell.randomPoint()](../hex-grid/src/main/java/hex/grid/HexCell.java) never added the cell's centre, so every point landed near the origin. The rhombus maths was also wrong: about 59% of points fell outside the cell, even for the cell at the origin.
- [x] **The map is regenerated on every call** (confirmed). [Deferred](../map-generator/src/main/java/generator/Deferred.java) didn't cache, so `allPlanets()` and `homeworlds()` returned different planet objects with different IDs.
- [x] **Homeworlds can be closer than 30** (confirmed). [HexGridOrigins](../map-generator/src/main/java/generator/classic/HexGridOrigins.java) used cells of radius 15, which only guarantees 15.
- [x] **Planet types don't keep their minimum distance** (confirmed). `HexGridPoint`, now replaced by [HexRegion](../map-generator/src/main/java/generator/classic/HexRegion.java), used cells of half the needed radius.
- [x] **New planets ignore most existing ones** (confirmed). Only homeworlds and planets of the same type were checked, and daughter worlds weren't checked at all.
- [x] **Free planets drift away from the homeworlds** (confirmed). They were only added at the edge of existing planets. They are now placed in the homeworlds' cells and the cells around them.
- [ ] **Planet IDs differ for the same seed** (from reading). `PlanetId` is a random UUID, so the same seed gives the same map with different IDs.
- [ ] **Fewer than 3 planets per race still creates 3** (from reading). [ClassicGeneratedPlanets](../map-generator/src/main/java/generator/classic/ClassicGeneratedPlanets.java) doesn't check its arguments.

### Ships, tech and cargo

- [x] **Tech levels are shared** (confirmed). The [TechLevels](../galaxy-core/src/main/java/galaxy/ship/TechLevels.java) copy constructor reused the same mutable `TechLevel` objects. Researching engines doubled an existing ship's speed for free. `TechLevel` and `TechLevels` are now immutable.
- [x] **New ships ignore the race's tech** (confirmed). [ShipGroupBuildProduction](../galaxy-core/src/main/java/galaxy/production/ShipGroupBuildProduction.java) always built at level 1. As in OpenGS (`ShipType.adjustTech`), new ships now get the race's levels rounded to two decimals, and level 0 for components they don't have.
- [ ] **Upgrades ignore the ship's design** (from reading). [ShipGroup.upgrade()](../galaxy-core/src/main/java/galaxy/ship/ShipGroup.java) takes over the given levels as they are, even lower ones. OpenGS adjusts them with `adjustTech` first and never lowers a level (`UpgradeShips`, `TechBlock.setMax`). Only tests call it so far.
- [x] **Loading cargo into an empty ship group loses it** (confirmed). [EmptyCargo.add()](../galaxy-core/src/main/java/galaxy/cargo/EmptyCargo.java) returned an empty cargo. This caused all 11 `galaxy-core` test failures at `b0c9de1`.
- [ ] **Ship groups can be overloaded** (confirmed). [ShipGroup.load()](../galaxy-core/src/main/java/galaxy/ship/ShipGroup.java) compares only the new cargo with the capacity, not what is already loaded. A group with capacity 15 accepted two loads of 15.
- [ ] **Unknown cargo types load as no cargo** (from reading). [JsonShipGroups](../galaxy-core/src/main/java/galaxy/context/JsonShipGroups.java) turns any cargo type it doesn't know, such as a misspelled one, into `EmptyCargo`. Only a missing `cargo` should mean that.

### Planets and production

- [ ] **Population grows too fast above the planet's size** (from reading). [CappedPopulation.grow()](../galaxy-core/src/main/java/galaxy/planet/CappedPopulation.java) adds 8% of the total, including colonists. OpenGS adds a percentage of the population capped at the planet's size (`StandardProduction.production6`).
- [x] **Replacing a science or upgrade production crashes** (confirmed). `cancel()` returned `null` in [ResearchScienceProduction](../galaxy-core/src/main/java/galaxy/production/ResearchScienceProduction.java) and [ShipGroupUpgradeProduction](../galaxy-core/src/main/java/galaxy/production/ShipGroupUpgradeProduction.java), so `Productions.start()` threw a `NullPointerException`.
- [x] **Building ships can fail when materials exactly cover the effort** (confirmed). Rounding made the needed materials slightly more than the stored ones, so withdrawing them threw an exception. Capital and ships now share `Planet.manufacture()`, which handles this case.
- [ ] **Ship building lacks a rounding allowance** (from reading). OpenGS adds 0.005 (`Utils.HALFLIMIT`) to the effort in `Ship_Production.production3`, so a ship that is short by a tiny amount is still finished. Ours doesn't, and could finish it a turn later.

### Orders and turns

- [ ] **`StartProduction` doesn't check who owns the planet** (from reading). See [StartProduction](../galaxy-core/src/main/java/galaxy/order/StartProduction.java).
- [ ] **A failed cargo load loses the cargo** (from reading). [LoadShipGroup](../galaxy-core/src/main/java/galaxy/order/LoadShipGroup.java) takes it from the planet before the ship group checks capacity.
- [ ] **`SendShipGroup` ignores a wrong origin** (from reading). [SendShipGroup](../galaxy-core/src/main/java/galaxy/order/SendShipGroup.java) checks that the group is in orbit, but not that it orbits the given origin.
- [ ] **`StandardTurn` drops phase results** (from reading). [StandardTurn](../galaxy-core/src/main/java/galaxy/phase/StandardTurn.java) passes the original `context` to every phase. Harmless while phases change the context in place.

### Battles

All in [galaxy-battle](../galaxy-battle/src/main/java/galaxy/battle/BattleGenerator.java), compared with OpenGS's `StandartBattleGenerator` (`src/objects/battle`).

- [x] **Battles can run forever** (confirmed). There is no stalemate check, so two ships that can't hurt each other never stop.
- [x] **Weapons with attack 1 or less count as unarmed** (confirmed). `Attackers` tests the logarithm of the attack value, which is 0 or less for these. The light perforators and the first "terrorist" ship in [ship-type.md](ship-type.md) are affected.
- [x] **Destroyed ships can keep firing** (from reading). The attacker list is never refreshed.
- [x] **Destroyed ships can be targeted again in the same salvo** (from reading). If their race was just eliminated, this can throw a `NullPointerException`.
- [x] **There are no rounds** (from reading). In OpenGS each armed ship fires once per round; here the attacker is picked at random every time.
- [x] **Shots are limited to the number of targets** (from reading). A ship with 9 guns facing one target fires only once.
- [x] **Diplomacy is ignored** (from reading). Every race attacks every other.
- [x] **The random seed is always 1337** (from reading). It should be passed in.
- [x] **`BattleMathTest` fails** (confirmed by the saved report). It expected a defence value of 3.21 and got 10.0. The test was wrong: 10.0 matches the OpenGS formula.
- [x] **There is no battle report** (from reading). `generate()` returns only the survivors. OpenGS's `generate()` returns a `Battle`: the planet and phase, each group's ship count before and after (`ShipGroupState`), and a protocol of `Shot`s (hunter type, target type, result, repeat count). The protocol is filtered by each race's `BATTLEPROTOCOL` level (`OFF`, `HITS`, `MISSES`, `ALL`, default `MISSES`) and capped by `Battle.MaxShieldsShots` and `Battle.MaxAlwaysShieldsShots`.
- [ ] **Survivors keep the whole group's cargo** (from reading). `Survivors` resizes a group with `new ShipGroup(group, count)`, which copies the total cargo to the smaller group, so each surviving ship carries more than before and the group can exceed its capacity.
- [ ] **Saved battle reports are large** (confirmed). `BattleReportJson` writes indented JSON with one object per shot: 870 KB for a battle of 4,327 shots. The bundled four-race battle has about 57,000 shots. A replay will want a compact form, such as unindented JSON or shots packed as numbers.
- [ ] **Results are not compared with OpenGS** (from reading). The generator follows the rules of `StandartBattleGenerator` and uses random numbers in the same order, but nothing checks it against OpenGS. `BattleRegressionTest` only checks that our own battles don't change. Run OpenGS's `BatSim` and our generator on the same fleets: with the same seed the battles should match exactly, and over many seeds the averages should.
- [ ] **Every group at the planet fights** (confirmed in OpenGS). OpenGS's `FightPhase` adds all groups at the planet, but only `IN_ORBIT` groups fight (`addGroup(group, inBattle)`); the others are listed as `Out_Battle`. Ours has no such flag. It matters once battles are connected to `CombatPhase`.
- [ ] **No GUARD relation** (confirmed in OpenGS). Besides war and peace, OpenGS has `GUARD`: peace, except at the race's own planet, where it is at war (`Race.atWar(race, planet)`). Our `Diplomacy` has only `WAR` and `PEACE`, and a battle has no planet to check.
- [ ] **Battles have no planet** (from reading). OpenGS adds the planet's owner to the battle even when it has no ships there, and names the planet in the report. Ours always prints `Unidentified_Planet`.
- [ ] **Capture, splinters and containers are missing** (from reading). OpenGS's optional battle filters (`Battle.CAPTURE`, `Battle.SPLINTERS`, `Battle.CONTAINERS` in `game.properties`) aren't ported.
- [ ] **Fleet order changes the battle** (from reading). Ships are laid out in the order each fleet collection lists them, so a fleet passed as a `HashSet` can give a different battle for the same seed. Sort groups by `ShipGroupId`, or document that the order matters.

### Battle simulator

All in [galaxy-battle/src/main/java/galaxy/battle/app](../galaxy-battle/src/main/java/galaxy/battle/app/BattleSimulatorApp.java).

- [ ] **No repeat mode** (from reading). One run is one battle, so one random sample. OpenGS's `BatSim` runs N battles with different seeds and prints averages per race: ships and mass before and after, and the % of battles survived. That is what's needed to compare ship designs.
- [ ] **No statistics per ship type** (from reading). For each ship type it would help to see ships lost, ships destroyed, shots fired and hit rate.
- [ ] **No summary per round** (from reading). Ships left per race after each round can be worked out from the report, but isn't printed. It is useful for analysis and for pacing a replay.
- [ ] **A saved report can't be printed again** (from reading). `report.file` saves a battle as JSON, but nothing reads it back. An option such as `--report battle.json` should print its statistics, tables and protocol.
- [ ] **Only three built-in fleets** (from reading). There is no way to describe your own ship types and groups. A fleet file, in `BatSim`'s text format (`Race Ships` / `Race Groups` sections) or in JSON, would allow exact comparisons with OpenGS.
- [ ] **No tech levels** (from reading). Every ship has level 1 in all four techs. A setting such as `race.<name>.tech` is needed.
- [ ] **The output is very long** (confirmed). The bundled config prints about 7,700 lines, mostly the group tables (256 groups per `system` fleet). Options: a short mode with groups added up per ship type, or writing the text report to a file.
- [ ] **The app's `logback.xml` is in the library's jar** (from reading). `galaxy-battle/src/main/resources/logback.xml` sets up logging for the app, but every module that depends on `galaxy-battle`, such as a future jME replay, gets it too, and Logback uses whichever `logback.xml` it finds first. Moving the app to its own small module would fix this.
- [ ] **`BattleConfig` copies `MapConfig`** (from reading). Both load a bundled properties file and lay the user's file over it. The shared part could go to the common sub-project suggested for `Deferred` below.

## Missing pieces

- [ ] All 12 turn phases are empty.
- [ ] Combat isn't connected to `CombatPhase`.
- [ ] `ResearchScienceProduction` and `ShipGroupUpgradeProduction` are empty. Science splits the planet's effort between several techs by ratio.
- [ ] Orders to split, join, break, gift and unload ship groups, and to name a planet.
- [ ] Saving a game; only loading exists.

Added from the notes in this folder, after checking them against the code:

- [ ] **Population growth never runs.** The notes say it always runs in the background on populated planets. `PopulationGrowProduction` is only used in tests, and `Productions` allows one production per planet. It fits better as a step in `ProductionPhase`, after the other productions, as in OpenGS.
- [ ] **Ship groups can't be removed.** `ShipGroups` has no remove method. Combat losses, joining and breaking up groups all need one.
- [ ] **Ships in hyperspace can't move.** `InHyperspace` has coordinates, but nothing updates them by speed each turn. `MovePhase` needs this.
- [ ] **Transfer and upgrade never finish.** There is no way back from `InTransfer` or `InUpgrade` to orbit, and a ship group's owner can't change.
- [ ] **Cargo routes.** There is no order to set a route. In OpenGS, routes are what the load phase works on, so `LoadCargo` depends on this.
- [ ] **Game settings.** `QuitBySleep` needs its number of turns from a config, and no active code reads one. `examples/config.json` doesn't have this setting either.
- [ ] **Victory conditions** aren't defined anywhere, in the notes or the code.
- [ ] **UI views:** galaxy (strategic), planet and ship design.

## Decisions to make

- [ ] **Is an upgrade an order or a production?** The notes lean towards a production that takes the planet's whole turn. In OpenGS it is an order that uses part of the planet's effort, and the rest still goes to production. If it becomes a production, the `InUpgrade` state may not be needed.
- [ ] **When does a gifted ship group change owner?** The notes have a transfer state that returns to orbit. In OpenGS ownership changes at once, and only groups already launched get the transfer state, which then returns to launched.
- [ ] **Does a turn change the game state or return a new one?** `Phase.execute()` returns a new `GameContext`, but orders and productions change the existing one. Suggestion: `void execute(GameContext)`, which also settles the `StandardTurn` bug above. Small values such as `TechLevels` and `Materials` are already immutable.
- [ ] **Should domain classes parse JSON themselves?** `Planet`, `Race`, `ShipType` and others have a constructor taking a `JsonNode`. It is short and convenient, but ties the rules to Jackson. `JsonShipGroups` keeps parsing separate. Suggestion: put loading and saving in one package.

Already settled by the code (open questions in [todo.md](todo.md)): ship types and tech levels belong to the race; planets and ship groups belong to the context.

## Test cases from the notes

Ship designs are written as `engines guns calibre shields cargo`. All tech levels are 1.

- [x] **Stalemate:** two "unbreakable" ships, `0 1 10 188 0`. Neither can hurt the other, so the battle must end with both alive.
- [x] **Barrel against stone:** the stone `0 1 9 189 0` can only be hurt by an attack above about 25.2. A barrel `49.5 1 29.5 19 1` must sometimes destroy it; a ship with calibre 20 never can.
- [x] **Calibre 1 is armed:** a light perforator `49.5 58 1 19 1` must be able to destroy an unshielded drone `1 0 0 0 0`.
- [x] **Many guns, few targets:** a heavy perforator `49.5 29 2 18.5 1` against one shielded drone `1 0 0 3 0` must be able to fire more than once per round. Each shot has a chance of about 11%.

## Rule sources

**The primary source of truth is the OpenGS code**, revision 849 of its trunk, described in [opengs-overview.md](opengs-overview.md). It is not part of this repository; keep it next to it, in `../opengs-code-r849-trunk`. When sources disagree, OpenGS wins.

The others are for background and explanations:

- [Galaxy wiki, economy page](https://wiki.galaxylegend.ru/wiki/%D0%AD%D0%BA%D0%BE%D0%BD%D0%BE%D0%BC%D0%B8%D0%BA%D0%B0), should match OpenGS
- [OpenGS project page](https://sourceforge.net/projects/opengs/)
- [GalaxyNG manual](https://galaxyng.sourceforge.net/manual.php.html)
- [Учебник Галаксианина (Galaxy player's textbook)](http://www.uplanet.eu/elric/uchebnik/strategy.html), in Russian. **Some of its formulas are for other Galaxy versions**, so check them against OpenGS before using them. The site menu leads to the rules of several Galaxy versions and the differences between servers. Other useful pages under the same path: [`formula.html`](http://www.uplanet.eu/elric/uchebnik/formula.html) (main formulas), `planets.html` (capturing and developing planets), `tehi.html` (technologies), `flotostroenie.html` (fleet building) and `sovety.html` (tips and undocumented features).

## Better organization

- [x] **Simplify small wrappers.** `MaxOffence`, `MinDefence` and `Cached` could be methods or fields. They were removed when battles were rewritten.
- [ ] **Move `Deferred` to a common sub-project.** It delays expensive calculations until they are needed, so it is useful beyond `map-generator`. `shared` isn't suitable, because it pulls in the UI libraries.
- [ ] **Put game constants in one place.** 5000, 20, 8 and 1.08 are scattered through the code.
- [ ] **Remove `v01`–`v05` from the working tree.** They hold about 520 of the 680 Java files. Tag the commit first, so the old UI code is easy to find.
- [ ] **Mock less in tests.** `StartProductionTest` uses fake planets, so it can't notice missing ownership checks.
- [ ] **Make `Cargo.add()` keep its promise.** `Cargo.add()` accepts any `Cargo`, but throws for a different kind.
- [ ] **Give productions only what they need.** Every `Production` receives the whole `GameContext`, but only `ShipGroupBuildProduction` uses it, and only for ship groups.
- [ ] **Decide what `GameContext` hides.** It is an interface, but returns the concrete classes `Races`, `Planets`, `ShipGroups` and `Productions`.
- [ ] **Pass the planet distribution in.** `ClassicGeneratedPlanets` always creates its own `ClassicPlanetDistribution`.
- [ ] **Don't fight a battle in a constructor.** The `BattleSimulation` constructor generates the fleets and fights the whole battle.
- [ ] **Replace static methods with objects.** `BattleReportJson` has only static methods, and so has `FleetKinds`. Smaller static helpers are left in `galaxy-core` (`Planet`, `Productions`, `Races`, `ShipTypes`), `galaxy-battle` (`BattleConfig`, `BattleGroupTables`, `BattleProtocol`, `BattleStatistics`, `WeightedShipGroup`), `map-generator` (`AsciiMap`, `ClassicGeneratedPlanets`, `HexRegion`, `PlanetKind`) and `shared` (`FlatShadedMesh`). Named factories such as `MapConfig.load()` are fine.

## Suggested order of work

1. Fix the shared tech levels, then build new ships with the race's tech. (Both are done, as is the map spacing.)
2. Run one real turn: build a ship, send it, move it, arrive, and grow population. Skip combat at first.
3. Add saving, then test that a game survives save and load.
4. Battles: the rework using `StandartBattleGenerator` as the reference is done. Next, compare results with OpenGS's `BatSim`; then add a repeat mode and statistics per ship type to the battle simulator; then fleet files and tech levels; and move the app's logging config out of `galaxy-battle` before the jME replay starts. The planet, GUARD and orbit-only items come with connecting battles to `CombatPhase`.
5. Only then start on the UI.
