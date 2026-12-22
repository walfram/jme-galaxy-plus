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

- [ ] **Tech levels are shared** (confirmed). The [TechLevels](../galaxy-core/src/main/java/galaxy/ship/TechLevels.java) copy constructor reuses the same mutable `TechLevel` objects. Researching engines doubled an existing ship's speed for free.
- [ ] **New ships ignore the race's tech** (from reading). [ShipGroupBuildProduction](../galaxy-core/src/main/java/galaxy/production/ShipGroupBuildProduction.java) always builds at level 1. This hides the bug above, so fix the shared tech levels first.
- [x] **Loading cargo into an empty ship group loses it** (confirmed). [EmptyCargo.add()](../galaxy-core/src/main/java/galaxy/cargo/EmptyCargo.java) returned an empty cargo. This caused all 11 `galaxy-core` test failures at `b0c9de1`.
- [ ] **Ship groups can be overloaded** (confirmed). [ShipGroup.load()](../galaxy-core/src/main/java/galaxy/ship/ShipGroup.java) compares only the new cargo with the capacity, not what is already loaded. A group with capacity 15 accepted two loads of 15.

### Planets and production

- [ ] **Population grows too fast above the planet's size** (from reading). [CappedPopulation.grow()](../galaxy-core/src/main/java/galaxy/planet/CappedPopulation.java) adds 8% of the total, including colonists. OpenGS adds a percentage of the population capped at the planet's size (`StandardProduction.production6`).
- [ ] **Replacing a science or upgrade production crashes** (confirmed for science). `cancel()` returns `null` in [ResearchScienceProduction](../galaxy-core/src/main/java/galaxy/production/ResearchScienceProduction.java) and [ShipGroupUpgradeProduction](../galaxy-core/src/main/java/galaxy/production/ShipGroupUpgradeProduction.java), so `Productions.start()` throws a `NullPointerException`.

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

- [ ] **Choose one state style.** `Phase` returns a new context, but everything inside changes in place. Suggestion: `void execute(GameContext)`, with small values such as `TechLevels` and `Materials` made immutable.
- [ ] **Move JSON out of the model.** `Planet`, `Race` and `ShipType` parse themselves. Put loading and saving in one package.
- [x] **Simplify small wrappers.** `MaxOffence`, `MinDefence` and `Cached` could be methods or fields. They were removed when battles were rewritten.
- [ ] **Move `Deferred` to a common sub-project.** It delays expensive calculations until they are needed, so it is useful beyond `map-generator`. `shared` isn't suitable, because it pulls in the UI libraries.
- [ ] **Put game constants in one place.** 5000, 20, 8 and 1.08 are scattered through the code.
- [ ] **Remove `v01`–`v05` from the working tree.** They hold about 520 of the 680 Java files. Tag the commit first, so the old UI code is easy to find.
- [ ] **Mock less in tests.** `StartProductionTest` uses fake planets, so it can't notice missing ownership checks.

## Suggested order of work

1. Fix the shared tech levels. (The map spacing is done.)
2. Run one real turn: build a ship, send it, move it, arrive, and grow population. Skip combat at first.
3. Add saving, then test that a game survives save and load.
4. Rework battles using `StandartBattleGenerator` as the reference, and compare results with OpenGS's `BatSim`.
5. Only then start on the UI.
