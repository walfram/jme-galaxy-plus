# Problem list

Started as a review of the active modules at commit `b0c9de1` (2026-12-04). Last checked against the code at `cbb165d` (2026-12-23). For what the project contains, see the [README](../README.md).

Tick items off as they are fixed; ticked items are removed in later clean-ups and stay in git history. Each problem is marked with how it was found:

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

Distances come from the Galaxy wiki, as noted by the maintainer: homeworlds at least 30 apart, daughter worlds 5 to 10 from their homeworld, and the distances per planet type in [ClassicPlanetDistribution](../map-generator/src/main/java/generator/classic/ClassicPlanetDistribution.java). OpenGS reads these from settings, and its copy has no values for them. An older copy had a `mapgen.properties` that only set `Planets.Distance.Min=20`, which would rule out such daughter worlds. As in OpenGS, a new planet keeps its own type's distance from every planet already placed.

- [x] **Planet IDs differ for the same seed** (from reading). `PlanetId` is a random UUID, so the same seed gives the same map with different IDs. **Done:** planets are numbered from 1, as in OpenGS, in a random order that depends only on the seed (`PlanetNumbers`).
- [x] **Fewer than 3 planets per race still creates 3** (from reading). [ClassicGeneratedPlanets](../map-generator/src/main/java/generator/classic/ClassicGeneratedPlanets.java) doesn't check its arguments. **Done:** fewer than 3 planets per race, or no races, is now an `IllegalArgumentException`.

### Ships, tech and cargo

- [x] **Upgrades ignore the ship's design** (from reading). [ShipGroup.upgrade()](../galaxy-core/src/main/java/galaxy/ship/ShipGroup.java) takes over the given levels as they are, even lower ones. OpenGS adjusts them with `adjustTech` first and never lowers a level (`UpgradeShips`, `TechBlock.setMax`). Only tests call it so far. **Done:** `upgrade()` fits the levels to the design first and keeps the higher level of each tech.
- [x] **Ship groups can be overloaded** (confirmed). [ShipGroup.load()](../galaxy-core/src/main/java/galaxy/ship/ShipGroup.java) compares only the new cargo with the capacity, not what is already loaded. A group with capacity 15 accepted two loads of 15. **Done:** `load()` compares with `availableCapacity()`, which leaves out what is already loaded. The capacity of each ship is now also rounded to two decimals, as in OpenGS.
- [x] **Unknown cargo types load as no cargo** (from reading). [JsonShipGroups](../galaxy-core/src/main/java/galaxy/context/JsonShipGroups.java) turns any cargo type it doesn't know, such as a misspelled one, into `EmptyCargo`. Only a missing `cargo` should mean that. **Done:** an unknown or missing cargo type is now an `IllegalArgumentException`; only a missing `cargo` means `EmptyCargo`.

### Planets and production

- [x] **Population grows too fast above the planet's size** (from reading). [CappedPopulation.grow()](../galaxy-core/src/main/java/galaxy/planet/CappedPopulation.java) adds 8% of the total, including colonists. OpenGS adds a percentage of the population capped at the planet's size (`AbstractProduction.production6`). **Done:** `grow()` adds 8% of the capped population, so colonists no longer add to growth.
- [x] **Ship building lacks a rounding allowance** (from reading). OpenGS adds 0.005 (`Utils.HALFLIMIT`) to the effort in `Ship_Production.production3`, so a ship that is short by a tiny amount is still finished. Ours doesn't, and could finish it a turn later. **Done:** ship building adds the same 0.005 (`SHIP_EFFORT_ALLOWANCE`); capital doesn't, as in OpenGS.

### Orders and turns

- [x] **`StartProduction` doesn't check who owns the planet** (from reading). See [StartProduction](../galaxy-core/src/main/java/galaxy/order/StartProduction.java). **Done:** the order fails if the race doesn't own the planet.
- [ ] **`StartProduction` can name two different planets** (from reading). The order and the production each hold a planet, and nothing checks that they are the same. A race could order its own planet to run a production made for another one.
- [x] **A failed cargo load loses the cargo** (from reading). [LoadShipGroup](../galaxy-core/src/main/java/galaxy/order/LoadShipGroup.java) takes it from the planet before the ship group checks capacity. **Done:** the order checks that the cargo fits and is of the same kind before taking it from the planet.
- [ ] **Loading too many colonists fails** (from reading). [LoadShipGroup](../galaxy-core/src/main/java/galaxy/order/LoadShipGroup.java) loads as much capital or materials as the planet has, but throws an exception when more colonists are asked for than it has. OpenGS loads what is there for every cargo type (`ShipGroup.load`). Our code that limits the amount is commented out.
- [x] **`SendShipGroup` ignores a wrong origin** (from reading). [SendShipGroup](../galaxy-core/src/main/java/galaxy/order/SendShipGroup.java) checks that the group is in orbit, but not that it orbits the given origin. **Done:** it checks the origin and, as in OpenGS, refuses ships without speed and leaves a group in orbit when it is sent to the planet it is already at.
- [x] **`StandardTurn` drops phase results** (from reading). [StandardTurn](../galaxy-core/src/main/java/galaxy/phase/StandardTurn.java) passed the original `context` to every phase and ignored what the earlier ones returned. **Done:** phases change the game in place and `execute()` returns nothing, so there is no result to drop.

### Battles

All in the package [galaxy.battle](../galaxy-core/src/main/java/galaxy/battle/BattleGenerator.java) of `galaxy-core`, compared with OpenGS's `StandartBattleGenerator` (`src/objects/battle`).

- [x] **Survivors keep the whole group's cargo** (from reading). **Done:** `new ShipGroup(group, count)` and `ShipGroup.loseShips` keep only the share of the ships that are left, as in OpenGS, which stores cargo per ship. The rest is lost.
- [ ] **Saved battle reports are large** (confirmed). `BattleReportJson` writes indented JSON with one object per shot: 870 KB for a battle of 4,327 shots. The bundled four-race battle has about 57,000 shots. A replay will want a compact form, such as unindented JSON or shots packed as numbers.
- [x] **Results are not compared with OpenGS.** **Done** (confirmed): OpenGS's `StandartBattleGenerator`, which `BatSim` runs, and our generator were given the same fleets and seeds, and every shot and every survivor matched. That covers 60,000 random battles of 2 to 5 races, with one-sided wars, unarmed ships, missing shields and loaded cargo, and the built-in fleets with 6 seeds, including the 3 in `BattleRegressionTest`. Not covered: groups that don't fight, `GUARD`, planets and the battle filters, which ours doesn't have (see below).
- [ ] **Every group at the planet fights** (confirmed in OpenGS). OpenGS's `FightPhase` adds all groups at the planet, but only `IN_ORBIT` groups fight (`addGroup(group, inBattle)`); the others are listed as `Out_Battle`. Ours has no such flag. It matters once battles are connected to `CombatPhase`.
- [ ] **No GUARD relation** (confirmed in OpenGS). Besides war and peace, OpenGS has `GUARD`: peace, except at the race's own planet, where it is at war (`Race.atWar(race, planet)`). Our `Diplomacy` has only `WAR` and `PEACE`, and a battle has no planet to check.
- [ ] **Battles have no planet** (from reading). OpenGS adds the planet's owner to the battle even when it has no ships there, and names the planet in the report. Ours always prints `Unidentified_Planet`.
- [ ] **Destroyed ships leave nothing on the planet** (confirmed in OpenGS). An optional battle rule in OpenGS, `Splinters`, which is off unless a game turns it on (`Battle.UseSplinters` or `Battle.Options`). After the battle the planet gets materials, `(ship mass + cargo) / 2`, and industry, `ship mass / 10`, summed over all destroyed ships of every race. Ship mass is without cargo. Only capital and materials count as cargo; colonists are simply lost. Needs a planet in the battle. Whether we use it is under "Decisions to make".
- [ ] **Capture and containers are missing** (from reading). Two more optional battle filters of OpenGS (`Battle.CAPTURE` and `Battle.CONTAINERS` in `game.properties`) aren't ported.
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
- [x] **The app's `logback.xml` is in the library's jar** (from reading). **Done:** the battle rules moved to `galaxy-core`, so `galaxy-battle` is now only the app, and a jME replay doesn't need it.

## Missing pieces

- [ ] 8 of the 12 turn phases are empty; `ShipTransfer`, `SendShipGroupsPhase`, `MovePhase` and `ProductionPhase` work.
- [ ] Combat isn't connected to `CombatPhase`.
- [ ] `ResearchScienceProduction` does nothing yet; it is only saved and loaded. Science splits the planet's effort between several techs by ratio.
- [ ] **Upgrading ship groups.** Decided: an order, as in OpenGS (see "Decisions to make"). It needs an `UpgradeShipGroup` order, the effort spent this turn on `Planet` (productions use what is left, and it is reset after production), and a phase before `ProductionPhase` that returns upgraded groups to orbit. The empty `ShipGroupUpgradeProduction` has been removed.
- [ ] Orders to split, join, break, gift and unload ship groups, and to name a planet.
- [x] Saving a game; only loading existed. **Done:** `GameContext.serializeTo` writes the form `JsonGameContext` reads, and `SavedGameTest` saves, loads and saves again and compares the JSON. Writing it to a file is left to the application.
- [x] **Loading skips part of a race and of ship building** (from reading). **Done:** diplomacy (`alliances`), sciences and unfinished ship mass (`excess`) are read and written.

Added from earlier design notes (since removed from this folder), after checking them against the code:

- [x] **Population growth never runs.** **Done:** `ProductionPhase` grows the population of every owned planet after all productions, as in OpenGS. It is a hidden step, `PopulationGrowth`, that players can't order; it replaces `PopulationGrowProduction`.
- [ ] **Planets without a production make nothing** (from reading). In OpenGS a colonized planet starts with capital (`Galaxy.DefaultProductionType=CAP`). Ours only grows its population until a production is ordered.
- [x] **Ship groups can't be removed.** **Done** for combat: `ShipGroups.lose` takes away destroyed ships and removes a group that has none left. Joining and breaking up groups will need their own transitions.
- [x] **Ships in hyperspace can't move.** **Done:** `MovePhase` moves them by their speed on a wrap-around `GalaxyMap`, starting in the turn they are sent. The map's size is part of `GameContext` and of the save file (`map.size`).
- [ ] **Ships can be sent any distance.** In OpenGS the destination must be within 40 (`Galaxy.MaxDistanceToSend`) times the race's engine level of one of its own planets (`Galaxy.canSendTo`).
- [ ] **A launched group can't be redirected.** OpenGS lets a group be sent again, or recalled to its planet, until the turn runs (`ShipGroup.canSend`). `SendShipGroup` only accepts groups in orbit.
- [ ] **Generated maps have no size.** The map generator returns planets around (0, 0) but no size for `GalaxyMap`, and it measures the distances between planets without wrapping around (`OccupiedPoints`). The size must leave enough room between planets at opposite edges.
- [ ] **Fleets.** In OpenGS, groups can be joined in a fleet that travels at the speed of its slowest group (`objects/Fleet.java`). `fleets` and `fleetId` in the save file are ignored, and lost when the game is saved again.
- [ ] **Upgrades never finish and ship groups can't change owner.** There is no way back from `InUpgrade` to orbit. Transfers do finish: `ShipTransfer` returns them to `Launched`. `ShipGroup.owner` is final, so a gift replaces the group with one of the new owner, who also gets a copy of the ship type.
- [ ] **Cargo routes.** There is no order to set a route. In OpenGS, routes are what the load phase works on, so `LoadCargo` depends on this.
- [ ] **Game settings.** `QuitBySleep` needs its number of turns from a config, and no active code reads one.
- [ ] **Victory conditions** aren't defined anywhere, in the notes or the code.
- [ ] **UI views:** galaxy (strategic), planet and ship design.

## Decisions to make

- [x] **Is an upgrade an order or a production?** **Decided:** an order, as in OpenGS (`UpgradeShips`, `EndUpgradePhase`). It raises the tech levels at once and spends part of the planet's effort; the rest still goes to production in the same turn (confirmed by running OpenGS). If the effort doesn't cover the full cost, the group gets a partial upgrade. The group stays in `InUpgrade`, unable to fight or be sent, until just before production.
- [x] **When does a gifted ship group change owner?** **Decided:** at once, as in OpenGS (`GiftShips`, `TransferPhase`). A group in orbit, in upgrade or in hyperspace keeps its state under the new owner. Only a launched group gets the transfer state, so the new owner can't redirect it; the transfer phase, before the first combat, returns it to launched. If its destination is out of the new owner's range, it goes back to orbit instead.
- [x] **Does a turn change the game state or return a new one?** **Decided:** it changes the existing one, as orders and productions already do, and as in OpenGS. `Phase.execute()` is now `void execute(GameContext)`. Small values such as `TechLevels` and `Materials` stay immutable. A phase that fails halfway leaves the state half changed, so save the game before each turn once saving exists.
- [x] **Should domain classes parse JSON themselves?** **Decided:** yes, and they write it themselves too. Loading keeps the `JsonNode` constructors, with separate readers such as `JsonShipGroups` where parsing needs lookups or a choice of type. For saving, each object gets a `void serializeTo(ObjectNode target)` method, as in `stash/v03` ([Planet](../stash/v03/galaxy-domain/src/main/java/galaxy/Planet.java)), so private state can be saved without getters. There is no shared `Serializable` interface as in `stash/v02`; existing interfaces such as `Production` and `ShipGroupState` get the method themselves. Small values read and write their own key, as in `v03`: `new Size(planetJson)` reads `size` and `serializeTo` puts it back. `Materials` is the exception: `Planet` reads and writes its `materials`, because `Materials.serializeTo` writes a ship group's cargo. `CappedPopulation` and `CappedIndustry` write the keys that `PopulationOf` and `IndustryOf` read. The rules stay tied to Jackson; that is accepted. `stash/v04` tried separate JSON implementations of each domain interface.
- [ ] **Do destroyed ships leave materials and industry on the planet?** OpenGS has this as an option, off by default (`Splinters`, see "Battles"). Options: always on, always off, or a setting per game.

Already settled by the code: ship types and tech levels belong to the race; planets and ship groups belong to the context.

## Rule sources

**The primary source of truth is the OpenGS code**, revision 849 of its trunk, described in [opengs-overview.md](opengs-overview.md). It is not part of this repository; keep it next to it, in `../opengs-code-r849-trunk`. When sources disagree, OpenGS wins.

The others are for background and explanations:

- [Galaxy wiki, economy page](https://wiki.galaxylegend.ru/wiki/%D0%AD%D0%BA%D0%BE%D0%BD%D0%BE%D0%BC%D0%B8%D0%BA%D0%B0), should match OpenGS
- [OpenGS project page](https://sourceforge.net/projects/opengs/)
- [GalaxyNG manual](https://galaxyng.sourceforge.net/manual.php.html)
- [Учебник Галаксианина (Galaxy player's textbook)](http://www.uplanet.eu/elric/uchebnik/strategy.html), in Russian. **Some of its formulas are for other Galaxy versions**, so check them against OpenGS before using them. The site menu leads to the rules of several Galaxy versions and the differences between servers. Other useful pages under the same path: [`formula.html`](http://www.uplanet.eu/elric/uchebnik/formula.html) (main formulas), `planets.html` (capturing and developing planets), `tehi.html` (technologies), `flotostroenie.html` (fleet building) and `sovety.html` (tips and undocumented features).

## Suggested order of work

1. **Production** (done). `ProductionPhase` runs all productions, then grows population. Fix the owner check in `StartProduction`. *Done when* a planet builds a ship and grows in one turn.
2. **Movement** (done). Distance and map size, launch, travel and arrival. Fix the origin check in `SendShipGroup`. *Done when* a test builds a ship, sends it and sees it arrive.
3. **Saving** (done). `serializeTo`, the constructor changes, the loading gaps and the new shape of `InTransfer`. From then on, new state gets its `serializeTo` when it is written. *Done when* saving, loading and saving again gives the same JSON.
4. **Combat.** Battles match OpenGS (done). Losses can be applied to ship groups (done). Next, connect `CombatPhase` and `BombingPhase`, with the planet, GUARD and orbit-only items. *Done when* a turn with a battle runs from start to finish.
5. **Remaining rules.** The sending range, redirecting launched groups, a map size for generated maps, fleets, upgrading, gifting, splitting, joining and unloading ship groups, cargo routes, science, quitting and victory. *Done when* a game can be played to the end without a UI.
6. **UI.** Galaxy, planet and ship design views.

**Battle simulator**, at any time, since the game doesn't depend on it: a repeat mode and statistics per ship type, then fleet files and tech levels.
