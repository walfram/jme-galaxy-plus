# Problem list

Started as a review of the active modules at commit `b0c9de1` (2026-12-04). Last checked against the code at `5b2b6b2` (2026-12-24). For what the project contains, see the [README](../README.md).

Tick items off as they are fixed; ticked items are removed in later clean-ups and stay in git history. Ticked decisions stay until they are built. Each problem is marked with how it was found:

- **confirmed**: reproduced by running the code, or shown by a saved failing test
- **from reading**: seen in the code, not reproduced

**Summary:** the design is good and worth keeping. A turn now runs combat, bombing, ship upgrades, production, unloading, population growth, movement and cargo routes, races can leave the game, and it can be won. None of its phases is empty any more. Filling in the missing rules comes next, before any further redesign.

## What is good

- **Clear structure:** orders, phases, productions and game context are easy to follow, and much smaller than the OpenGS `Galaxy` and `Race` classes.
- **Ship group states:** `InOrbit`, `Launched` and `InHyperspace` as records, with checked transitions in `ShipGroups`.
- **Faithful formulas:** capital, materials, ship building and effort match OpenGS.
- **No UI dependency in the rules**, which makes them easy to test.

## Bugs

### Battles

All in the package [galaxy.battle](../galaxy-core/src/main/java/galaxy/battle/BattleGenerator.java) of `galaxy-core`, compared with OpenGS's `StandartBattleGenerator` (`src/objects/battle`).

Results match OpenGS (confirmed): with the same fleets and seeds, every shot and every survivor was the same in 60,000 random battles of 2 to 5 races, and for the built-in fleets with 6 seeds. Not covered: groups that don't fight, `GUARD` and planets, which were added later, and the battle filters, which ours doesn't have (see below).

- [ ] **Saved battle reports are large** (confirmed). `BattleReportJson` writes indented JSON with one object per shot: 870 KB for a battle of 4,327 shots. The bundled four-race battle has about 57,000 shots. A replay will want a compact form, such as unindented JSON or shots packed as numbers.
- [x] **Every group at the planet fights** (confirmed in OpenGS). Fixed: `CombatPhase` lets only groups in orbit fight.
- [ ] **Groups in upgrade aren't in the battle report** (from reading). They don't fight, but OpenGS lists them as `Out_Battle` (`addGroup(group, inBattle)`), and their owner as a witness. Ours leaves them out. It matters now that ship groups can be upgraded.
- [x] **No GUARD relation** (confirmed in OpenGS). Besides war and peace, OpenGS has `GUARD`: peace, except at the race's own planet, where it is at war (`Race.atWar(race, planet)`). Fixed: `Diplomacy.GUARD`, checked by `Race.atWarWith(race, planet)`.
- [x] **Battles have no planet** (from reading). Fixed: `CombatPhase` adds the planet's owner to the battle, and `PlanetBattle` keeps the planet with its report. The battle simulator still prints `Unidentified_Planet`, because its battles have no planet.
- [ ] **Capture and containers are missing** (from reading). Besides `Splinters` (see "Decisions to make"), two more optional battle filters of OpenGS (`Battle.CAPTURE` and `Battle.CONTAINERS` in `game.properties`) aren't ported.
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

## Missing pieces

- [x] One of the 13 turn phases is empty: `LoadCargo`. Fixed with cargo routes, see "Missing pieces".
- [x] **Races never leave the game.** Fixed: `QuitBySleep` (silent players, and the `QuitGame` order) and `QuitByLostAll`. Matches OpenGS (confirmed): in 30,000 random games of 30 turns, every race left in the same turn as with its `QuitBySleepPhase`, `QuitByLostAllPhase` and `Race.quit`, with the same left of its planets and ships. How much an exploding planet loses is random in both, so only its limits were compared. One small difference: any order cancels an earlier `QuitGame`, while in OpenGS it takes a new list of orders.
- [x] Combat isn't connected to `CombatPhase`.
- [ ] **A relation is declared to one race at a time** (from reading). In OpenGS, one order can declare it to all races or to a whole team (`SetDiplomacyState`); ours needs a `DiplomacyChange` per race.
- [ ] **Battle and bombing reports aren't saved.** `GameContext.battles()` and `bombings()` keep those of the current turn, and they are lost when the game is closed. OpenGS writes battles to a separate file per turn. The turn number they need is now there (`GameContext.turn()`).
- [ ] **No reports per player** (from reading). OpenGS shows a bombing only to its witnesses, the races with ships at the planet, and also says what the planet was producing (`PlanetBombings`). Ours records neither. OpenGS also announces a race that will leave in 3 turns or fewer (`QuitBySleepPhase`); `Race.quitCountdown` has the number.
- [ ] **Only the default bombing rule** (from reading). A game of OpenGS can choose another one with `Galaxy.BombingGenerator`, such as siege, capture, or damage weakened by the owner's shields (`objects/bombing`).
- [x] **Upgrading ship groups.** Fixed: the `UpgradeShipGroup` order spends the planet's effort, and `EndUpgradePhase` returns the groups to orbit before production. Levels and effort match OpenGS (confirmed): 1.2 million random orders gave the same result as its own `UpgradeShips`.
- [x] **Splitting ship groups.** Fixed: the `SplitShipGroup` order, in any state. The other orders take no number of ships, unlike in OpenGS; split the group first.
- [x] **A fleet can't be upgraded as a whole** (from reading). Fixed: `UpgradeFleet`. Every group gets the same part of its upgrade, as in OpenGS.
- [x] **Joining ship groups.** Fixed: the `JoinEqualShipGroups` order, and the `JoinShipGroups` phase for races that gave no orders. Matches OpenGS (confirmed): 200,000 random sets of groups, some of them split and in hyperspace, gave the same groups as its `Race.concateGroups`.
- [x] **Unloading ship groups and settling planets.** Fixed: the `UnloadShipGroup` order, and `UnloadPhase` for races that turned on automatic unloading (`ChangeAutoUnload`). Matches OpenGS (confirmed): 400,000 random groups and planets, with up to three orders or phases each, gave the same result as its `UnloadShips` and `UnloadPhase`.
- [x] **Naming planets.** The name was loaded and saved, but nobody could change it. Fixed: the `NamePlanet` order. Names are unique. Matches OpenGS (confirmed): 1,000,000 random orders, with names it accepts as they are, were accepted and refused alike (`NamePlanet`).
- [x] **Tiny cargo loads are accepted** (from reading). Fixed: `LoadShipGroup` refuses less than 0.01 per ship, as OpenGS does (`LoadShips`).
- [x] **Ships can't be scrapped.** Fixed: the `ScrapShipGroup` and `ScrapFleet` orders. The ships become materials at the planet, and partly capital if the race's cargo level is above 1. Capital and materials on board become materials, colonists are lost. Matches OpenGS (confirmed): 60,000 random games with scrapped groups and fleets gave the same planets and ships as its `ScrapShipsToCapitals`, apart from rounding errors.
- [x] **A ship type can't be renamed.** Fixed: the `NameShipType` order, which also renames all ships of the type. If the race already has the same design under the new name, the two types become one. Matches OpenGS (confirmed): 48,000 random games gave the same ship types and ships as its `RenameShipType`, apart from rounding errors.
- [ ] **Orders can't be given for a later turn** (from reading). In OpenGS they can (`DeferredOrder`).
- [ ] **A tiny stock is loaded** (from reading). If the planet has no more than 0.005 per ship, OpenGS loads nothing into an empty group and doesn't say so (`ShipGroup.load`). Ours loads it.

Added from earlier design notes (since removed from this folder), after checking them against the code:

- [x] **Planets without a production make nothing** (from reading). In OpenGS a planet gets capital when it gets an owner (`Galaxy.DefaultProductionType=CAP`). Fixed: ours does this for newly settled planets and for the home planets of a new game. OpenGS has a separate setting for home planets (`HomePlanets.Production`), but its copy has no value for it, so capital is our choice. Only a hand-written game file can still have an owned planet without a production.
- [x] **Ships can be sent any distance.** Fixed: `SendingRange`, checked by `SendShipGroup`. The destination must be within 40 times the race's engine level of one of its own planets. Matches OpenGS (confirmed): 1,000,000 random cases, half of them close to the limit, gave the same answer as its `Galaxy.canSendTo`.
- [x] **A launched group can't be redirected.** Fixed: until the turn runs, `SendShipGroup` can send it somewhere else, or back to the planet it starts from, which cancels the launch. Matches OpenGS (confirmed): 300,000 random games with four orders each gave the same result as its `SendShips`.
- [ ] **Groups can't turn back in hyperspace or intercept others** (from reading). OpenGS has orders for both (`RecallShips`, `InterceptShips`), but its `game.properties` gives them no order letter, so a game with those settings can't use them.
- [x] **Generated maps have no size.** Fixed: `GeneratedPlanets.map()`. `FittedMap` makes the map as wide as the area with planets plus the largest minimum distance, so planets at opposite edges are never too close, and moves the planets to the middle. In 6,000 random maps every minimum distance held across the edges too (confirmed).
- [x] **A generated map can't be started as a game.** Fixed: `NewGame` gives each race its home planets, and the map generator app can save the game. As in OpenGS, a race starts without ship types, because players design them on their first turn. In 400 random games of 20 turns, saving and loading halfway made no difference (confirmed).
- [x] **A game doesn't know its turn number.** Fixed: `GameContext.turn()`, saved with the game. As in OpenGS (from reading), a new game is at turn 0, and running a turn adds 1 before anything else happens (`Galaxy.generate`).
- [ ] **No app plays the game.** A saved game can only be loaded, given orders and run from code.
- [x] **Fleets.** Groups couldn't travel together, and `fleetId` in the save file was ignored. Fixed: `Fleets`, kept by `ShipGroups`, and the orders `JoinFleet`, `LeaveFleet`, `MergeFleets`, `RenameFleet`, `DisbandFleet`, `SendFleet`, `UpgradeFleet`, `LoadFleet` and `UnloadFleet`. Cargo routes and automatic unloading leave fleets alone. Matches OpenGS (confirmed): in 300,000 random games of up to 6 turns, its orders and phases gave the same fleets, places, levels, cargo and planets, apart from rounding errors: ours ignores them when it compares cargo and places, OpenGS doesn't.
- [x] **Ship groups can't change owner.** Fixed: the `GiftShipGroup` and `GiftFleet` orders. `ShipGroup.owner` is final, so a gift replaces the group with one of the new owner, with the same ID; the new owner also gets a copy of the ship type. Matches OpenGS (confirmed): 180,000 random games with gifts between two races gave the same owners, ship types, states, fleets and cargo as its `GiftShips` and `TransferPhase`, apart from rounding errors and the two differences below.
  - The groups of a fleet are handed over in the order they joined the game, in OpenGS in the order they joined the fleet. It only matters when two new ship types get numbers: which one is `_2` and which `_3`.
  - A launched group and one in transfer can't be in the same fleet until the turn runs, even with the same destination. OpenGS allows it.
- [ ] **Planets can't be given away** (from reading). OpenGS has an order for it that is off by default (`GiftShipsOrPlanet`, `GiftPlanet`).
- [x] **Cargo routes.** There is no order to set a route. Fixed: `SetRoute` and `CancelRoute`, `Routes`, `LoadCargo`, and `UnloadPhase` at the end of a route. If several races bring colonists to a free planet, the one with the most settles it, and a tie is decided at random. Matches OpenGS (confirmed): 300,000 random games of 3 turns, half of them with races competing for a free planet, gave the same loads, launches, stocks and owners as its `LoadPhase` and `UnloadPhase`, apart from exact ties.
- [ ] **Game settings.** Only the victory condition can be set per game so far, in the map generator's properties file. **Decided:** once there is a UI, the settings of a game come from an object such as `GameOptions`. After how many turns silent races leave is fixed (`GalaxyConstants`), and their planets always explode, while OpenGS has settings for both (`Quit.*`, `Galaxy.ExplodePlanets`). The sending range is fixed at 40, while OpenGS reads it from the settings, where 0 means no limit (`Galaxy.MaxDistanceToSend`).
- [x] **Victory conditions** aren't defined anywhere, in the notes or the code. **Decided:** by default one race or an alliance wins, with more than two thirds of all votes, and both can be configured. Fixed: `VictoryCheck`, the package `victory` and the `VoteFor` order. New games take the condition from the map generator's properties file and keep it. Matches OpenGS (confirmed): 600,000 random games ended the same way, with the same winners, as with its `AllianceVictory`, `SoleVictory` and `ElectionVictory`.
- [ ] **Other ways to end a game** (from reading). OpenGS can also end it after a number of turns (`LimitedTurn`), at a random turn (`RandomTurn`), when one race is far enough ahead of the second (`Breakaway`), by an alliance that needs a smaller share the bigger it is (`ProgressiveAllianceVictory`), and for teams or species. Its game master can also continue a finished game.
- [ ] **UI views:** galaxy (strategic), planet and ship design.

## Decisions to make

- [x] **Is an upgrade an order or a production?** **Decided:** an order, as in OpenGS (`UpgradeShips`, `EndUpgradePhase`). It raises the tech levels at once and spends part of the planet's effort; the rest still goes to production in the same turn (confirmed by running OpenGS). If the effort doesn't cover the full cost, the group gets a partial upgrade. The group stays in `InUpgrade`, unable to fight or be sent, until just before production.
- [x] **When does a gifted ship group change owner?** **Decided:** at once, as in OpenGS (`GiftShips`, `TransferPhase`). A group in orbit, in upgrade or in hyperspace keeps its state under the new owner. Only a launched group gets the transfer state, so the new owner can't redirect it; the transfer phase, before the first combat, returns it to launched. If its destination is out of the new owner's range, it goes back to orbit instead.
- [ ] **Do destroyed ships leave materials and industry on the planet?** (confirmed in OpenGS) Ours leave nothing. OpenGS has this as an optional battle rule, `Splinters`, which is off unless a game turns it on (`Battle.UseSplinters` or `Battle.Options`). After the battle the planet gets materials, `(ship mass + cargo) / 2`, and industry, `ship mass / 10`, summed over all destroyed ships of every race. Ship mass is without cargo. Only capital and materials count as cargo; colonists are simply lost. Needs a planet in the battle. Options: always on, always off, or a setting per game.

Already settled by the code: ship types and tech levels belong to the race; planets and ship groups belong to the context.

## Differences from OpenGS on purpose

- **Loading cargo the planet has none of** is refused with an error. OpenGS loads nothing and doesn't say so.
- **Splitting off all ships of a group**, or more, is refused with an error. OpenGS leaves the group as it is and doesn't say so.
- **A ship type and a science can have the same name**, or the name of a built-in production. OpenGS refuses this because its orders refer to all of them by name; ours use objects, and a saved game stores the kind of production separately.
- **Planet names can have any characters and any length.** OpenGS replaces characters it doesn't know with `_`, cuts names at 30, and refuses numbers and a few words, because its orders are text. Ours only refuse blank names, names in use and the number of another planet.

## Map generator distances

Distances come from the Galaxy wiki, as noted by the maintainer: homeworlds at least 30 apart, daughter worlds 5 to 10 from their homeworld, and the distances per planet type in [ClassicPlanetDistribution](../map-generator/src/main/java/generator/classic/ClassicPlanetDistribution.java). OpenGS reads these from settings, and its copy has no values for them. An older copy had a `mapgen.properties` that only set `Planets.Distance.Min=20`, which would rule out such daughter worlds. As in OpenGS, a new planet keeps its own type's distance from every planet already placed.

## Map generator size

**Decided:** the map is fitted around the planets. OpenGS does it the other way round: it chooses the size first, places planets anywhere on it and enlarges it if they don't fit (`AutosizeMapGenerator`). Ours places them on hexagonal cells that grow in an irregular shape, so maps are larger and emptier near the corners. With 10 races and 10 planets each, they are 399 to 730 wide, usually about 540. OpenGS would start at roughly 150 to 250 (estimated from its formula, since its settings for planet types are missing).

## Rule sources

**The primary source of truth is the OpenGS code**, revision 849 of its trunk, described in [opengs-overview.md](opengs-overview.md). It is not part of this repository; keep it next to it, in `../opengs-code-r849-trunk`. When sources disagree, OpenGS wins.

The others are for background and explanations:

- [Galaxy wiki, economy page](https://wiki.galaxylegend.ru/wiki/%D0%AD%D0%BA%D0%BE%D0%BD%D0%BE%D0%BC%D0%B8%D0%BA%D0%B0), should match OpenGS
- [OpenGS project page](https://sourceforge.net/projects/opengs/)
- [GalaxyNG manual](https://galaxyng.sourceforge.net/manual.php.html)
- [Учебник Галаксианина (Galaxy player's textbook)](http://www.uplanet.eu/elric/uchebnik/strategy.html), in Russian. **Some of its formulas are for other Galaxy versions**, so check them against OpenGS before using them. The site menu leads to the rules of several Galaxy versions and the differences between servers. Other useful pages under the same path: [`formula.html`](http://www.uplanet.eu/elric/uchebnik/formula.html) (main formulas), `planets.html` (capturing and developing planets), `tehi.html` (technologies), `flotostroenie.html` (fleet building) and `sovety.html` (tips and undocumented features).

## Suggested order of work

Production, movement, saving, combat, bombing, upgrading, splitting, joining, unloading, the sending range and redirecting are done, a game can be started from a generated map, races can leave it, and it can be won. New state gets its `serializeTo` when it is written.

1. **Playing without a UI.** An app that loads a saved game, takes orders and runs the turn. *Done when* a game can be played to the end with it.
2. **UI.** Galaxy, planet and ship design views.

**Battle simulator**, at any time, since the game doesn't depend on it: a repeat mode and statistics per ship type, then fleet files and tech levels.
