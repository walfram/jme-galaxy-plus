# Refactoring plan for `galaxy-app`

_Written 2026-12-29, after a review of the module at commit `145a3fb`. **Done** on 2026-12-30; the next steps are in the [overhaul plan](overhaul-plan.md)._

**Goal:** smaller classes and packages, orders without a delay on large maps, and no rule written twice. What the player can do stays the same, apart from the messages in step 8.

Each step leaves a working program. The maintainer reviews and commits it before the next one starts.

## Why

| Problem | How it was found |
|---|---|
| `GameSessionState` has 809 lines. It switches views, runs turns, saves, takes orders back and gives every kind of order. `PlanetViewState` has about 20 methods that only pass calls on to it | from reading |
| A `GalaxySnapshot` takes 15 ms with 10 races and 20 planets each (717 ship groups, turn 25), and 2 ms with 5 races and 10 planets each. An order for ships in the planet view makes four of them, so about 60 ms | snapshot time measured, number of snapshots from reading |
| `menu` and `game` use each other, and so do `settings` and `galaxy.plus` | from reading |
| `Scrapping` repeats the formula of core's `Scrap`, and `UpgradePlan` part of core's `Upgrade`. If a rule changes, the player sees a wrong preview | from reading |
| `widgets` has 44 classes, `snapshot` 49 and `game` 21 | counted |

## Steps

### 1. One snapshot per action

- [x] In `GameSessionState`, make the snapshot once per action, after the order, and pass it to `refreshPlanet`, `choices`, `showPlanet`, `refreshDesignList` and `planetView.mark`.

**Done when** an order for ships makes one snapshot instead of four.

### 2. Faster visibility

`RaceVisibility.identifies` goes through all ship groups each time. A snapshot asks it for every planet and every foreign group.

- [x] `RaceVisibility.ships()` works out the planets the race sees once, not per foreign group.
- [x] A snapshot uses a `Visibility` that has worked out these planets once. `RaceVisibility.now()` makes it. This is a new class, `MomentaryVisibility`, because `RaceVisibility` must keep following the live game: `RaceVisibilityTest` relies on it.
- [x] `Surroundings` in `galaxy-players` works out once per search which planets the race sees, and which its ships are on their way to.

**Result:** both kinds of visibility give the same answers in a test. The snapshot of the large game takes about 1 ms instead of 16. The automatic players need about 55 ms per turn there instead of 460, and with the same seeds they play the same game.

### 3. No circles between packages

- [x] Move `GameOptions` from `menu` to `game`.
- [x] `GameSessionState` gets a `Runnable onLeave` instead of looking up `MainMenuViewState`.
- [x] Move `DebugShapesState` from `galaxy.plus` to `scene`.

**Done when** `game` doesn't import `menu`, and `settings` doesn't import `galaxy.plus` itself.

### 4. Split `widgets`

Only moves. `widgets` keeps what any view can use.

| Package | Classes |
|---|---|
| `widgets` | `Window`, `MessageWidget`, `FactsWidget`, `RenameWidget`, `ChoiceList`, `TableList`, `TableColumn`, `TableRenderer`, `TableRow`, `NumberField`, `WholeNumbers`, `IconButton`, `IconImage`, `HoverListener`, `CentredControl`, `TopBarControl`, `TopLeftControl`, `TopRightControl` |
| `widgets.map` | `TopMenuWidget`, `MenuActions`, `PlanetInfoWidget`, `PlanetListWidget`, `ShipGroupListWidget`, `ReportWidget`, `DiplomacyWidget`, `ScienceWidget`, `TargetWidget` |
| `widgets.planet` | `PlanetColumnWidget`, `PlanetWidget`, `PlanetOrders`, `ProductionWidget`, `RoutesWidget`, `ShipGroupsWidget`, `ShipOrders`, `FleetWidget`, `FleetOrders`, `UpgradeWidget`, `ScrapWidget`, `GiftWidget` |
| `widgets.design` | `DesignListWidget`, `DesignColumnWidget`, `DesignActions`, `ShipDesignWidget`, `ShipFiguresWidget` |

- [x] Move the classes.
- [x] Make public what is used across the new packages: `HoverListener` with its constructor, `Window.rename`, and in `RenameWidget` the constructor with an action and `offer`.

### 5. Split `snapshot`

Only moves. The new packages may use `snapshot`, but not the other way round.

| Package | Classes |
|---|---|
| `snapshot.ships` | `ShipGroupFacts`, `FleetFacts`, `FreeName`, `ShipSelection`, `Shipyard`, `UpgradePlan`, `UpgradeOffer`, `Upgrades`, `Scrapping`, `GiftOffer` |
| `snapshot.draft` | What the player types: `DesignDraft`, `ScienceDraft`, `ShipPart`, `PartSize`, `TypedName`, `ShipCount` |
| `snapshot.report` | `LastTurn`, `TurnReport`, `ReportLine` |
| `snapshot` | All others |

- [x] Move the classes and their tests.
- [x] Make public what is used across the new packages: `GalaxySnapshot.fleets`, `ShipGroupSnapshot.isSameWayAs`, and `PlayerSight` with `visibility`.

### 6. Split `GameSessionState`

- [x] **`PlayerTurn`**, without jMonkeyEngine: holds the `PlayedGame`, the player and the `UndoHistory`. It gives an order that can be taken back, takes it back, and makes the snapshot.

The commands turn what the player wants into orders for `PlayerTurn`. They return why an order was refused, but don't refresh any view. All of this is in `game.command` from the start, so step 7 doesn't move it.

- [x] **`ShipCommands` and `FleetCommands`** return a `ShipOutcome`: the ships stayed and are chosen next, they are gone, or the order was refused. `PlanetViewState` shows it.
- [x] **`PlanetCommands`, `DesignCommands` and `RaceCommands`.** The last one is for diplomacy, votes and sciences.
- [x] **`Views`**, a small interface to go to the map, a planet, ship design or the list of designs, or to choose a target. `GameSessionState` implements it.
- [x] The states of the views use the commands and `Views`, not `GameSessionState`. `PlanetViewState` still has a method for each button, because its widgets call it, but these now give the order themselves.
- [x] Unit tests for the commands, which now need no running program.

**Result:** `GameSessionState` only switches views, ends turns, saves and leaves, in 240 lines instead of 797.

### 7. Split `game`

Needs step 6. Otherwise the new packages would use each other in circles.

| Package | Classes |
|---|---|
| `game` | `GameSessionState`, `TurnRunner`, `Opponents`, `GeneratedGame`, `GameOptions` |
| `game.command` | `PlayerTurn`, the command classes and `Views` |
| `game.map` | `StrategicViewState`, `StrategicCameraState`, `StrategicUiState`, `InputManagementState`, `MapClicks`, `TargetState`, `EndingState`, `SaveWarningState` |
| `game.closeup` | `CloseUpCameraState`, `CloseUpInputState`, `PlanetViewState`, `ShipDesignState`, `DesignListState` |
| `game.input` | `ClickOrDrag`, `DoubleClick`, `PanelsAside`, `PanelUnderCursor` |

`game` uses the other four, and none of them uses `game`. `game.map` and `game.closeup` don't use each other.

`UndoHistory` stays in `saving`, because it reads and writes a `PlayedGame` through methods that only that package can see.

- [x] Move the classes and their tests, and make the four classes of `game.input` public.

### 8. Rules in one place, and smaller things

Independent of each other, and possible at any time.

- [x] **Scrapping and upgrades:** core works out the result (`Salvage`, `JointUpgrade`), and both the order and the preview use it.
- [x] **A save from a newer version** gets its own message instead of "can't be read". It is still put aside, as `game-newer.json`.
- [x] **Number of races:** the most is given once, by the race names in `GeneratedGame`, and not again in `NewGameWidget`. `scene` can't use `game`, so a test checks that `RaceColours` has a colour for each of them.
- [x] **Share of votes needed to win:** the text in `DiplomacyFacts` gets it from the game, not as fixed words.
- [x] **One state for messages over the map** in place of `EndingState` and `SaveWarningState`, which are nearly the same. It is `MessageState`, once for the end of the game and once for a game that can't be saved.
- [x] **Rename `scene.Route`** to `MapPath`, because core has a `Route` for cargo.
- [x] **Split `GalaxyPlusAppTest`** (1,958 lines, 57 tests) by view, with the clicking and waiting in a shared class, `AppTest`.

## In every step

- Steps 1 to 7 don't change what tests expect. Only imports, and how objects are created, may change in them.
- `./gradlew :galaxy-app:test` passes; for steps 2 and 8 also `./gradlew test`.
- Moves and other changes are separate commits, so that Git recognises the moved files.
- The package table and class names in [code-design.md](code-design.md) are brought up to date.

## Not part of this plan

New features, and "Safe and repeatable turns" from the [UI plan](ui-plan.md). That one is easier after step 6, because `PlayerTurn` is then the only place that holds the game.
