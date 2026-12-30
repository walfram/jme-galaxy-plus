# Problem list

Started as a review of the active modules at commit `b0c9de1` (2026-12-04). Last checked against the code at `e887818` (2026-12-25). For what the project contains, see the [README](../README.md).

Tick items off as they are fixed; ticked items are removed in later clean-ups and stay in git history. Ticked decisions stay until they are built. If a fix leaves something worth knowing, such as a difference from OpenGS, move it to the section where it belongs first. Each problem is marked with how it was found:

- **confirmed**: reproduced by running the code, or shown by a saved failing test
- **from reading**: seen in the code, not reproduced

**Summary:** the design is good and worth keeping. The rules of a normal game are complete: a game can be started from a generated map, played and won. Automatic players do so in the `full-game-test` module, and are the opponents in the app. People can't play a whole game yet, so the UI is being built.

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
- [ ] **Groups in upgrade aren't in the battle report** (from reading). They don't fight, but OpenGS lists them as `Out_Battle` (`addGroup(group, inBattle)`), and their owner as a witness. Ours leaves them out.
- [ ] **Capture and containers are missing** (from reading). Besides `Splinters` (see "Decisions to make"), two more optional battle filters of OpenGS (`Battle.CAPTURE` and `Battle.CONTAINERS` in `game.properties`) aren't ported.
- [x] **Fleet order changes the battle** (confirmed). Fleets are now a `List`, and the order is documented. They must not be sorted by `ShipGroupId`: new groups get random IDs, so the same game and seed would then give different battles.

### Battle simulator

All in [galaxy-battle/src/main/java/galaxy/battle/app](../galaxy-battle/src/main/java/galaxy/battle/app/BattleSimulatorApp.java).

- [ ] **No repeat mode** (from reading). One run is one battle, so one random sample. OpenGS's `BatSim` runs N battles with different seeds and prints averages per race: ships and mass before and after, and the % of battles survived. That is what's needed to compare ship designs.
- [ ] **No statistics per ship type** (from reading). For each ship type it would help to see ships lost, ships destroyed, shots fired and hit rate.
- [ ] **No summary per round** (from reading). Ships left per race after each round can be worked out from the report, but isn't printed. It is useful for analysis and for pacing a replay.
- [ ] **A saved report can't be printed again** (from reading). `report.file` saves a battle as JSON, but nothing reads it back. An option such as `--report battle.json` should print its statistics, tables and protocol.
- [ ] **Only three built-in fleets** (from reading). There is no way to describe your own ship types and groups. A fleet file, in `BatSim`'s text format (`Race Ships` / `Race Groups` sections) or in JSON, would allow exact comparisons with OpenGS.
- [ ] **No tech levels** (from reading). Every ship has level 1 in all four techs. A setting such as `race.<name>.tech` is needed.
- [ ] **The output is very long** (confirmed). The bundled config prints about 7,700 lines, mostly the group tables (256 groups per `system` fleet). Options: a short mode with groups added up per ship type, or writing the text report to a file.

### Tests

- [x] **App tests failed now and then** (confirmed), for three reasons, all in `GalaxyPlusAppTest`, which is now split into the classes that extend `AppTest`. **Done:** a test that drags a planet to a corner uses a fixed map, because near the edge of a map the camera stops earlier. Double-clicks are made with a `StandingClock`, because on a busy computer they were too slow. Tests wait until the menu bar has its full width before they click on it.

## Missing pieces

- [x] **Impossible ship designs are accepted** (from reading). **Done:** `DefineShipType` refuses them, by the rules in `DesignRules`. OpenGS's `DefineShipType` refuses a component between 0 and 1, guns without a caliber or a caliber without guns, and a ship with no components. Ours only refuses negative numbers. A ship without mass would be built in absurd numbers.
- [ ] **Any name is accepted for a ship type** (from reading). OpenGS's `DefineShipType` also refuses names of products, names with "research" in them and invalid identifiers. Ours refuses only blank names and those in use. The app allows at most 15 characters.
- [ ] **A relation is declared to one race at a time** (from reading). In OpenGS, one order can declare it to all races or to a whole team (`SetDiplomacyState`); ours needs a `DiplomacyChange` per race.
- [ ] **Battle and bombing reports aren't saved.** `GameContext.battles()` and `bombings()` keep those of the current turn, and they are lost when the game is closed. OpenGS writes battles to a separate file per turn. The turn number for that is `GameContext.turn()`. The app saves the short text it shows for the last turn, but not the battles themselves.
- [ ] **No reports per player** (from reading). OpenGS shows a bombing only to its witnesses, the races with ships at the planet, and also says what the planet was producing (`PlanetBombings`). Ours records neither; the app takes races that have ships there when the turn ends as witnesses. OpenGS also announces a race that will leave in 3 turns or fewer (`QuitBySleepPhase`); `Race.quitCountdown` has the number.
- [ ] **Only the default bombing rule** (from reading). A game of OpenGS can choose another one with `Galaxy.BombingGenerator`, such as siege, capture, or damage weakened by the owner's shields (`objects/bombing`).
- [ ] **Orders can't be given for a later turn** (from reading). In OpenGS they can (`DeferredOrder`).
- [ ] **A tiny stock is loaded** (from reading). If the planet has no more than 0.005 per ship, OpenGS loads nothing into an empty group and doesn't say so (`ShipGroup.load`). Ours loads it.
- [ ] **Groups can't turn back in hyperspace or intercept others** (from reading). OpenGS has orders for both (`RecallShips`, `InterceptShips`), but its `game.properties` gives them no order letter, so a game with those settings can't use them.
- [ ] **Planets can't be given away** (from reading). OpenGS has an order for it that is off by default (`GiftShipsOrPlanet`, `GiftPlanet`).
- [ ] **Game settings.** Only the victory condition can be set per game so far, in the map generator's properties file. **Decided:** once there is a UI, the settings of a game come from an object such as `GameOptions`. After how many turns silent races leave is fixed (`GalaxyConstants`), and their planets always explode, while OpenGS has settings for both (`Quit.*`, `Galaxy.ExplodePlanets`). The sending range is fixed at 40, while OpenGS reads it from the settings, where 0 means no limit (`Galaxy.MaxDistanceToSend`).
- [ ] **Other ways to end a game** (from reading). OpenGS can also end it after a number of turns (`LimitedTurn`), at a random turn (`RandomTurn`), when one race is far enough ahead of the second (`Breakaway`), by an alliance that needs a smaller share the bigger it is (`ProgressiveAllianceVictory`), and for teams or species. Its game master can also continue a finished game.
- [ ] **People can't play the game yet.** The app shows the map and planets of a new game, ends turns against automatic players, defines, renames and removes ship types, renames planets, chooses what planets produce, sends, loads, unloads, upgrades, joins, scraps and gives away ships, sets cargo routes, forms and sends fleets, declares war and peace, gives votes away, saves and continues a game, and reports what happened in a turn, but can't give other orders. That still works only from code, as `full-game-test` does. See the [UI plan](ui-plan.md).

## Decisions to make

- [ ] **Do destroyed ships leave materials and industry on the planet?** (confirmed in OpenGS) Ours leave nothing. OpenGS has this as an optional battle rule, `Splinters`, which is off unless a game turns it on (`Battle.UseSplinters` or `Battle.Options`). After the battle the planet gets materials, `(ship mass + cargo) / 2`, and industry, `ship mass / 10`, summed over all destroyed ships of every race. Ship mass is without cargo. Only capital and materials count as cargo; colonists are simply lost. Needs a planet in the battle. Options: always on, always off, or a setting per game.

Already settled by the code: ship types and tech levels belong to the race; planets and ship groups belong to the context.

## Differences from OpenGS on purpose

- **What a race sees follows its orders at once.** If it scraps its last ship at a foreign planet, it no longer sees the planet. In OpenGS that takes until the next turn.
- **Orders for ship groups take no number of ships.** To do something with only some of them, split the group first. `SendPartOfGroup`, `LoadPartOfGroup`, `UnloadPartOfGroup`, `UpgradePartOfGroup`, `ScrapPartOfGroup`, `GiftPartOfGroup` and `JoinFleetWithPartOfGroup` do that by themselves.
- **In the app, no race leaves for being silent.** Ending the turn counts as a sign of life of all races, also without orders. In OpenGS turns run on a schedule, so silence means that a player is gone.
- **Any order cancels an earlier `QuitGame`.** In OpenGS it takes a new list of orders.
- **Rounding errors are ignored** when cargo, places and free space are compared. OpenGS compares some of them exactly, so equal groups may stay apart there that ours joins.
- **Gifts of a fleet:** its groups are handed over in the order they joined the game, in OpenGS in the order they joined the fleet. It only matters when two new ship types get numbers: which one is `_2` and which `_3`.
- **A launched group and one in transfer can't be in the same fleet** until the turn runs, even with the same destination. OpenGS allows it.
- **Home planets of a new game make capital.** OpenGS has a setting for it (`HomePlanets.Production`), but its copy has no value.
- **Loading cargo the planet has none of** is refused with an error, for a group or a fleet. OpenGS loads nothing and doesn't say so.
- **Splitting off all ships of a group**, or more, is refused with an error. OpenGS leaves the group as it is and doesn't say so.
- **A ship type and a science can have the same name**, or the name of a built-in production. OpenGS refuses this because its orders refer to all of them by name; ours use objects, and a saved game stores the kind of production separately.
- **Planet names can have any characters and any length.** OpenGS replaces characters it doesn't know with `_`, cuts names at 30, and refuses numbers and a few words, because its orders are text. Ours only refuse blank names, names in use and the number of another planet.

## Checked against OpenGS

These were compared by running the real OpenGS classes and ours on the same random cases. All gave the same results, apart from rounding errors and the differences above. The comparison programs aren't in this repository.

| Rule | OpenGS classes | Random cases |
|---|---|---|
| Battles | `StandartBattleGenerator` | 60,000 battles |
| Leaving the game | `QuitBySleepPhase`, `QuitByLostAllPhase`, `Race.quit` | 30,000 games; for exploding planets only the limits |
| Victory | `AllianceVictory`, `SoleVictory`, `ElectionVictory` | 600,000 games |
| Sending range | `Galaxy.canSendTo` | 1,000,000 cases |
| Sending and redirecting | `SendShips` | 300,000 games |
| Upgrading | `UpgradeShips` | 1,200,000 orders |
| Joining equal groups | `Race.concateGroups` | 200,000 sets of groups |
| Loading and unloading | `LoadShips`, `UnloadShips`, `UnloadPhase` | 400,000 groups and planets |
| Cargo routes | `LoadPhase`, `UnloadPhase` | 300,000 games, apart from exact ties, which are random |
| Fleets | the fleet orders and phases | 300,000 games |
| Gifts | `GiftShips`, `TransferPhase` | 180,000 games |
| Scrapping | `ScrapShipsToCapitals` | 60,000 games |
| Naming | `NamePlanet`, `RenameShipType` | 1,000,000 orders and 48,000 games, with names OpenGS accepts as they are |

## Whole games

`full-game-test` plays whole games automatically. After every turn it checks the game and goes on with a saved and loaded copy, which must have played the turn the same way as the original.

- **To the end:** three simple players settle, do research and attack until one wins by conquest, two allies win together, or only one race is left. Each game must end within 300 turns.
- **Random orders:** of all 32 kinds, possible or not. A refused order must change nothing except that it counts as given.

Besides the seeds in the tests, more than 800 games between simple players on maps for 2, 3 and 5 races were played once, and all of them had a winner, after 14 to 124 turns.

Not covered: cargo routes, sciences, upgrades and gifts are only used by random orders, not as part of a plan to win.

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

New state gets its `serializeTo` when it is written.

- **Next: the UI**, see the [UI plan](ui-plan.md).
- **Battle simulator**, at any time, since the game doesn't depend on it: a repeat mode and statistics per ship type, then fleet files and tech levels.
