# jme-galaxy-plus

A Java 21 reimplementation of **Galaxy Plus**, the turn-based space strategy game, intended to have a 3D interface built on [jMonkeyEngine](https://jmonkeyengine.org/). The rules follow [Open Galaxy Server (OpenGS)](https://sourceforge.net/projects/opengs/).

The project is currently a **game-rules library with tests, not a playable game**: apart from the [map generator](#map-generator) and [battle simulator](#battle-simulator) console apps, there is only the start of the game app (`./gradlew :galaxy-app:run`), which shows the map of a new game and its planets in 3D, designs ships, chooses what planets produce, sends, loads and unloads ships, and plays turns against automatic players. A turn runs combat, bombing, ship upgrades, production, population growth, movement, unloading and cargo routes, races can leave the game, and it can be won. What is missing is the rest of that app, and a few less important rules; see [docs/problems.md](docs/problems.md) for the details and what comes next.

## Modules

| Module | Purpose |
|---|---|
| `galaxy-core` | Game model and rules: planets, races, ship groups, cargo, production, orders, turn phases, [battles](#how-battles-work), loading and saving state as JSON. Also small general helpers in the packages `common` (such as `Settings` and `JsonNumber`) and `random` |
| `galaxy-battle` | The [battle simulator](#battle-simulator), a console app for trying out battles without a game, and its built-in fleets; uses `galaxy-core` |
| `galaxy-players` | Automatic players that give orders for a race: they send scouts, settle, do research and attack, and only use what the race can see; uses `galaxy-core`. They are the opponents in `galaxy-app` and play the games of `full-game-test` |
| `map-generator` | Generates a galaxy from race count, planets per race and seed; uses `galaxy-core` and `hex-grid`. Includes a [console app](#map-generator) |
| `galaxy-app` | The game app in jMonkeyEngine, so far its main menu, the map of a new game and a view of each planet; uses `galaxy-core`, `galaxy-players`, `map-generator` and `jme-shared` |
| `hex-grid` | Hexagonal grid maths, used to space planets apart |
| `full-game-test` | Tests only: automatic players play whole games, which are checked after every turn |
| `jme-shared` | jMonkeyEngine helpers (meshes, materials, cursor picking, debug grid), and the dark and light UI themes; used by `galaxy-app` and `ship-designer` |
| `ship-designer` | An app for working on the shape of the ships, separate from the game (`./gradlew :ship-designer:run`). So far it shows a prototype hull: drag with a mouse button to rotate, and use the wheel to zoom. A grid of world units and arrows along the axes show its size and direction. Uses `galaxy-core` and `jme-shared` |

### How `galaxy-core` fits together

- **`GameContext`** holds the whole game state: the turn number, how the game is won, the map, races, planets, ship groups, productions, cargo routes, and the battles, bombings and other news of the current turn. `JsonGameContext` reads it from JSON, and `GameContext.serializeTo` writes it, without the battles, bombings and news. A new game is at turn 0, and each run of `StandardTurn` starts by adding 1.
- **`Order`** is a player action, given with `GameContext.give`, which also notes that the race gave orders this turn. Examples are `SendShipGroup` and `StartProduction`. Orders for ship groups apply to the whole group, except `SendPartOfGroup`, `LoadPartOfGroup`, `UnloadPartOfGroup` and `UpgradePartOfGroup`, which take a number of ships. For the others, split some ships off first with `SplitShipGroup`, which gives them the ID you choose.
- **`SendShipGroup`** can be given again until the turn runs: the last destination counts, and sending a group back to the planet it starts from cancels the launch. The range is checked each time, so a launch from a planet out of range can't be cancelled, only redirected.
- **`SendingRange`** says where a race can send ships: up to 40 times its engine level away from any planet it owns, wherever the ships are. A race without planets can't send any.
- **`Phase`** is one step of turn processing. `StandardTurn` lists them in order.
- **`Production`** is what a planet is working on: capital, materials, technology, a science (a mix of technologies) or ships. Each one is given what it needs when it is created, such as the ship groups to add new ships to.
- **Names:** planets on a generated map are named after their numbers. `NamePlanet` gives a planet of the race another name, which no other planet may have, and it keeps that name when its owner changes. Two names that differ only in case are different. `NameShipType` gives a ship type and all its ships a new name, unless it is being built. If the race already has the same design under that name, the two types become one.
- **`GalaxyConstants`** holds the fixed numbers of the rules, such as the cost of a tech level.

The orders, all in the package `galaxy.order`:

| About | Orders |
|---|---|
| Planets | `StartProduction`, `NamePlanet` |
| Ship types and sciences | `DefineShipType`, `NameShipType`, `RemoveShipType`, `DefineScience`, `RemoveScience` |
| Ship groups | `SendShipGroup`, `SendPartOfGroup`, `SplitShipGroup`, `JoinEqualShipGroups`, `UpgradeShipGroup`, `ScrapShipGroup`, `GiftShipGroup`, `GiftPartOfGroup` |
| Fleets | [Ten of their own](#how-fleets-work), `ScrapFleet`, `GiftFleet` |
| Cargo | `LoadShipGroup`, `LoadPartOfGroup`, `UnloadShipGroup`, `UnloadPartOfGroup`, `SetRoute`, `CancelRoute`, `ChangeAutoUnload` |
| The race | `DiplomacyChange`, `VoteFor`, `QuitGame` |

### How battles work

The battle rules are in `galaxy-core`, in the package `galaxy.battle`.

- **`CombatPhase`** runs twice a turn, before departure and after arrival. It fights a battle at every planet where enemies are in orbit, removes the destroyed ships and adds the report to `GameContext.battles()`, which is emptied when the next turn starts. Launched groups have already left and don't fight. `StandardTurn` can be given a random generator, to repeat a turn exactly.
- **`BattleGenerator`** fights one battle from the fleets and a seed, and returns a `BattleReport`. It doesn't change the fleets; `Survivors` works out what is left of them. The same fleets and seed always give the same battle.
- **`BattleReport`** is plain data: the races, each group before and after, and every shot in order. It can be saved as JSON and loaded again with `BattleReportJson`.

A battle follows OpenGS's `StandartBattleGenerator`:

- **Who fights:** an armed race fires on the races it is at war with, and on armed races at war with it. A race that declared `GUARD` to another is at war with it only at its own planets. A race with no enemies that is nobody's enemy only watches, as a witness.
- **Start:** a battle takes place only if at least one race can hurt an enemy. Otherwise the report has 0 rounds.
- **Rounds:** each armed ship fires once per round, in random order with all races mixed. It fires all its guns, each at a random enemy ship, including ships it can't hurt. A destroyed ship is out at once.
- **End:** a ship that can't hurt any remaining enemy stops firing for good. The battle ends when no ship is left to fire, by a win or a stalemate.

The report is also meant for a future 3D replay, so keep these when changing it:

- **It holds every shot.** Filtering by protocol level and merging identical lines happen only when printing.
- **Shots refer to groups, not ship types,** because two groups of one type can differ in tech or cargo. Ships within a group aren't tracked one by one; a replay picks which one fires or explodes.
- **A volley is one ship firing all its guns,** and names its round, so a replay can animate and pace the battle.
- **The replay belongs in its own module** that depends on `galaxy-core`, never the other way round.

### How bombing works

`BombingPhase` runs after the second combat and follows OpenGS's `DGBombingGenerator`:

- **Who bombs:** every armed ship group in orbit whose race is at war with the planet's owner. It needs no order, and surviving defenders don't prevent it. A race that declared `GUARD` never bombs.
- **Order:** the race with the most damage goes first, and the next one bombs what is left.
- **Damage:** industry becomes materials, then colonists and population die. If nobody survives, the planet is wiped out: only its materials stay, and it has no owner or production.

`GameContext.bombings()` keeps a `Bombing` for each, with the planet's condition before and after it, until the next turn starts.

### How upgrades work

New ships get the tech levels of their race, and keep them until they are upgraded. The `UpgradeShipGroup` order does that by the rules of OpenGS's `UpgradeShips`:

- **Where:** at a planet of the group's own race, in orbit. The same group can be upgraded again in the same turn. To upgrade only some of its ships, use `UpgradePartOfGroup`, which splits them off first.
- **What:** all techs (`HighestLevels`), one tech (`HighestLevel`), or one tech to a chosen level (`ChosenLevel`), up to the levels of the race.
- **Cost:** for each ship, 10 effort per unit of mass rebuilt, which is `mass × (new level − old level) / new level` for each component. The planet's production gets the effort that is left.
- **Too little effort:** the group gets the part of the upgrade the effort pays for.
- **During the turn:** the new levels count at once, but the group can't fight, bomb or be sent. `EndUpgradePhase` returns it to orbit after bombing, just before production.

### How joining works

Ship groups of one race join when their ships are the same (type, tech levels and cargo per ship) and so are their state and place. The earliest group keeps its ID, and the IDs of the others are gone. As in OpenGS, there are two ways:

- **By order:** `JoinEqualShipGroups` joins all equal groups of the race. There is no order for two chosen groups.
- **By itself:** the `JoinShipGroups` phase, three times a turn, but only for races that gave no orders this turn. A player's splits are therefore not undone in the same turn, but they are in a later turn without orders if the groups are still equal.

### How fleets work

Ship groups at the same place can form a fleet, which travels at the speed of its slowest group, so that all arrive together. The speed is worked out anew each turn. Fleets don't change how battles and bombing work.

| Order | What it does |
|---|---|
| `JoinFleet` | Adds a group, and starts the fleet if there is none with this name. The group leaves the fleet it was in |
| `JoinFleetWithPartOfGroup` | The same for some ships of a group, which it splits off first |
| `LeaveFleet` | Takes a group out |
| `MergeFleets` | Moves all groups to another fleet |
| `RenameFleet` | Gives the fleet a name the race doesn't use yet |
| `DisbandFleet` | Ends the fleet, its groups go on separately |
| `SendFleet` | Sends all groups, or none if one can't leave |
| `UpgradeFleet` | Upgrades all groups. If the effort isn't enough, each gets the same part of its upgrade |
| `LoadFleet` | Loads as much of one kind of cargo as fits or is in stock, shared by free space. Groups with other cargo are left out |
| `UnloadFleet` | Unloads everything, or nothing if one group can't unload there |

A group can still be given orders of its own. If it is sent with `SendShipGroup`, it leaves the fleet; otherwise it stays. Ships split off are in no fleet, and equal groups are joined only within the same fleet. A fleet ends with its last group. In a saved game, `fleetId` of a ship group is the name of its fleet.

### How scrapping works

`ScrapShipGroup` and `ScrapFleet` take ships apart at any planet, also an empty or foreign one, and the planet gets what is left. The ships can be in orbit, in upgrade, or launched but not yet gone.

- **Ships:** their mass divided by the race's cargo level, rounded to two decimals, becomes materials, and the rest becomes capital. A mass of 100 leaves 100 materials at level 1, and 50 materials and 50 capital at level 2.
- **Cargo:** capital and materials on board become materials. **Colonists are lost**, so unload them first.
- **To scrap only some ships**, use `ScrapPartOfGroup`. It splits them off first.

### How gifts work

A race can give ships to any other race still in the game, with `GiftShipGroup` or `GiftFleet`. The other race isn't asked. The ships change owner at once and keep their tech levels, cargo and IDs.

- **Where they are:** in orbit, in upgrade or in hyperspace, nothing changes but the owner. Launched ships go into the transfer state: the new owner can't redirect them, and they leave when the turn runs. If their destination is out of the new owner's [sending range](#how-galaxy-core-fits-together), they stay in orbit instead.
- **Ship types:** the new owner gets the design too. If the name already belongs to another design of theirs, the new one is called `Drone_2`, and so on.
- **To give only some ships of a group**, use `GiftPartOfGroup`. It splits them off first.
- **Fleets:** a group given alone leaves its fleet. A whole fleet stays together and is named after the giver, such as `Red_Strike`.

### How cargo and settling work

Ship groups carry colonists, capital or materials, one kind at a time. `LoadShipGroup` and `UnloadShipGroup` work at once, for groups in orbit, in upgrade, or launched but not yet gone.

- **Loading:** only at a planet of the group's own race. Only colonists the planet has no room for and capital its people can't use yet can be taken away.
- **Unloading:** capital and materials at any planet, even another race's. Colonists only at a planet of their own race or a free one.
- **Settling:** colonists unloaded at a free planet make their race its owner. Each unit of colonists becomes a population of 8, and the planet makes capital until it is ordered to do something else.
- **By itself:** a race can turn on automatic unloading with `ChangeAutoUnload`. `UnloadPhase`, after production, then unloads its groups in orbit of its own planets, unless they are in a fleet.

A **cargo route** moves goods every turn without new orders. `SetRoute` sets where a planet sends its colonists, capital, materials or empty ships, one route for each; `CancelRoute` ends it. A planet that loses its owner loses its routes.

- **Loading:** after the first combat of the turn, `LoadCargo` serves the routes in the order colonists, capital, materials, empty ships. It uses every group of the owner in orbit that has engines and a cargo bay, warships too, unless it is in a [fleet](#how-fleets-work). Empty groups are filled, groups that already carry the same goods are topped up, and both leave in the same turn. Groups with other cargo stay, and so do empty groups if there is next to nothing to load. A route out of the [sending range](#how-galaxy-core-fits-together) waits.
- **Unloading:** `UnloadPhase` unloads at the end of a route even if automatic unloading is off, whoever owns the planet; colonists only at an own or a free planet. If several races bring colonists to a free planet, the one with the most settles it, and a tie is decided at random.
- **Coming back:** set a route for empty ships at the other end, which works if that planet is your own.

### How races leave the game

At the start of a turn, before anything else, races can leave the game for good:

| Reason | When |
|---|---|
| The player gives no more orders | In the 11th turn after the last order, or in the 7th turn if there never was one |
| The player quits (`QuitGame`) | In the 4th turn after it; any other order before that cancels it |
| The race has no planets and no ships | At once; a single ship is enough to stay |

All its ships are gone. Its planets become free, without population, industry or production, but keep their materials. Planets of a race that was just silent also explode: each loses a random part of its size, at most as much as its effort. **This also happens in games you run from code:** give each race an order now and then, or call `Race.noteOrder()`.

### What a race can see

Where the planets are is known to everybody. `RaceVisibility` tells what else a race knows:

| What | When |
|---|---|
| Everything about a planet, and about all ships there | The race owns it, or has ships there. Ships given to it this turn don't count yet |
| Where foreign ships come from, their speed, mass and time of arrival | They are on their way to a planet of the race |
| Where other foreign ships are, but nothing about them | They are between planets, at most 30 x the engine level from a planet of the race |

The name of any other planet stays unknown, so it is called by its number, such as `#39`. Foreign ships at a planet never show where they are ordered to go. Races in peace don't share what they see; in OpenGS only members of a team do, and there are no teams here. `FullVisibility` hides nothing, for those who no longer play. The core doesn't stop anybody from looking at the whole `GameContext`, so an automatic player has to use `RaceVisibility` itself.

### How a game is won

A race has one vote per 1,000 population on its planets. It votes for itself until its player gives the votes to another race with `VoteFor`. At the end of each turn, `VictoryCheck` looks for winners. Who can win is set per game:

| Condition | Who wins, with more than the needed share of all votes |
|---|---|
| `alliance` | A race that votes for itself, or a ring of races that vote for each other (A for B and B for A). They win together |
| `single` | One race that votes for itself, with its own votes only |
| `elected` | One race that votes for itself, with its own votes and those given to it by races it has declared peace to |
| `none` | Nobody, the game goes on |

The default for new games is `alliance` with a share of two thirds; see the settings of the [map generator](#map-generator). The condition is saved with the game. The game also ends when no race is left. Once it is over, `GameContext.victory()` has the winners, and further orders and turns are refused.

Games created in code without a condition, and games saved before there was one, use `none`.

## Build and test

You need JDK 21 or newer; the classes always run on Java 21. With `JAVA_HOME` pointing to it:

```
./gradlew build
./gradlew test
```

`./gradlew :full-game-test:test` only plays the whole games. It prints how each game starts and ends, and the main events of those with seed 1. If a game fails, the message names the seed and the turn.

CI runs the build on pushes and pull requests to `master`.

Library versions are in [gradle/libs.versions.toml](gradle/libs.versions.toml). What all modules share, such as the Java version and the test setup, is in the convention plugin in [buildSrc](buildSrc/src/main/groovy/galaxy.java-conventions.gradle). Compiler warnings fail the build.

## Map generator

A console app that generates a galaxy and prints it as an ASCII map, followed by the number of planets, the map size and the number of planets of each type.

```
./gradlew :map-generator:run
./gradlew :map-generator:run --args="my-galaxy.properties"
```

The map is a square that wraps around. It is as wide as the area with planets plus 30, so planets at opposite edges keep their distance; the ASCII map shows only the area with planets.

Settings come from [map-generator/src/main/resources/conf.properties](map-generator/src/main/resources/conf.properties), which is bundled with the app. To change them, pass the path of your own properties file, such as `my-galaxy.properties` or `test.properties`. Its values are laid over the bundled ones, so it only needs the keys it changes. A relative path is looked up in the `map-generator/` folder.

| Key | Default | Meaning |
|---|---|---|
| `seed` | `1337` | Random seed; the same seed always gives the same map |
| `races` | ten names | The races, separated by commas. Each gets a homeworld, so their number decides how many there are |
| `map.width` | `100` | Width of the ASCII map in characters; the height follows from the map's shape |
| `victory.winners` | `alliance` | [Who can win](#how-a-game-is-won): `alliance`, `single`, `elected` or `none`. With a single race, use `none`, or it wins in the first turn |
| `victory.share` | `0.6667` | The share of all votes the winners must have more than, above 0 and below 1 |
| `game.file` | empty | Where to save a new game on this map as JSON; empty for no file. An existing file is never overwritten |

For example, a `map-generator/my-galaxy.properties` with this line generates a different galaxy:

```properties
seed=42
```

And with these it also starts a game for three races and saves it:

```properties
races=Red, Green, Blue
game.file=games/first.json
```

In a new game (`NewGame`) each race owns a homeworld and its two daughter worlds, which make capital until they get other orders. All races are at war, with technology levels of 1 and without ships or ship types, which players design on their first turn. `JsonGameContext` loads the file.

## Battle simulator

A console app that fights one battle between the races and fleets in its config. It prints the result and totals, a table per race, OpenGS-style tables of each race's groups before and after, and the battle protocol round by round. It can also save the whole battle as JSON, so it can be reviewed later or replayed.

```
./gradlew :galaxy-battle:run
./gradlew :galaxy-battle:run --args="my-battle.properties"
```

Settings come from [galaxy-battle/src/main/resources/battle.properties](galaxy-battle/src/main/resources/battle.properties), which is bundled with the app. Your own properties file is laid over it, as with the map generator, and a relative path is looked up in the `galaxy-battle/` folder. If your file sets `races`, the bundled `race.*` settings are dropped.

| Key | Default | Meaning |
|---|---|---|
| `seed` | `1337` | Random seed; the same seed and races always give the same fleets and the same battle |
| `races` | `Red, Green, Blue, Yellow` | Race names, separated by commas; letters, digits, `_` and `-` only |
| `fleet` | `system` | Fleet for every race without its own `race.<name>.fleet` |
| `race.<name>.fleet` | | Fleet for one race: `system`, `drones` or `armed-drones` (see the bundled file for what each holds) |
| `race.<name>.peace` | | Races this race won't fire on. Peace is one-way, as in the game; a race only watches when peace goes both ways with everyone present |
| `protocol` | `HITS` | How much of the battle protocol to print: `OFF`, `HITS`, `MISSES` or `ALL`. Identical lines in a row are printed once, with a count such as `(x12)` |
| `report.file` | empty | Where to save the battle as JSON; empty for no file |

For example, a `galaxy-battle/elves.properties` like this sets two races against a third that only watches:

```properties
races=Ork, Elf, Gnome
race.Ork.fleet=armed-drones
race.Elf.fleet=drones
race.Gnome.peace=Ork, Elf
race.Ork.peace=Gnome
race.Elf.peace=Gnome
report.file=build/elves-battle.json
```

To add a fleet kind, implement `galaxy.battle.fleet.FleetKind` and list it in `FleetKinds`.

## Other folders

- **`docs/`**: the [problem list](docs/problems.md), the [UI plan](docs/ui-plan.md), the [code design examples and exceptions](docs/code-design.md), an [overview of the OpenGS code](docs/opengs-overview.md), example [ship types](docs/ship-type.md), and [how UI themes work](docs/lemur-themes.md).
- **`stash/`**: earlier designs, `v01/` to `v05/`, kept for historical reasons. Not part of the build; see [History](#history).

## History

The project started in October 2025 as a jMonkeyEngine prototype and has been redesigned several times. The current `galaxy-core` was started in September 2026.

The earlier designs are kept in `stash/` for historical reasons:

| Folder | Archived | Contents |
|---|---|---|
| `stash/v01/` | July 2026 | The first generation: jMonkeyEngine apps, generator tools, a bot and several domain models |
| `stash/v02/` | August 2026 | `galaxy-core` with serialized game state, orders, phases and a generator app |
| `stash/v03/` | September 2026 | `galaxy-domain`, a simpler object model |
| `stash/v04/` | September 2026 | `galaxy-alternative`, based on interfaces, decorators and JSON-backed objects |
| `stash/v05/` | September 2026 | A small prototype of ship group state handling |

`stash/v01/` is the place to look for UI code to reuse: `stash/v01/dev-tools` (`GalaxyUiV2Main`) and `stash/v01/galaxy-app` (`GalaxyDevMain`).

## License

Copyright (C) 2025-2026 The jme-galaxy-plus authors

Licensed under the [GNU General Public License](LICENSE), version 3 or later (`GPL-3.0-or-later`). Parts of the code are ported from [OpenGS](https://sourceforge.net/projects/opengs/), which is under the GPL too. Images and libraries have their own licences; see [NOTICE.md](NOTICE.md).
