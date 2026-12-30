# Overhaul plan

_Written 2026-12-30, after a review of all modules at commit `a2b2e0a`, and changed the same day after a review of the plan. It follows the [refactoring plan](refactoring-plan.md) for `galaxy-app`, which is done._

**Goal:** a turn that fails does no harm, the same game and orders always give the same turn, and the largest classes left in the app get smaller.

Each step leaves a working program. The maintainer reviews and commits it before the next one starts.

## Why

| Problem | How it was found |
|---|---|
| A turn changes the live game. If it fails halfway, the game is half changed and the program closes | from reading |
| Turns in the app use random numbers without a seed. The same game and orders can give another turn after loading, and a failed turn can't be played again to find the mistake | from reading |
| Seven orders for a part of a ship group are nearly the same, about 330 lines. Each order must also remember to check everything before it changes anything | from reading |
| `StrategicUiState` (341 lines) handles five windows by hand, of which one is open at a time. `PlanetViewState` (313 lines) draws the planet and passes on about 25 button clicks | from reading |

## Part A: Safe and repeatable turns

The most important part, and the only one the player notices. Only the app changes.

`full-game-test` already plays every turn on the game and on a saved and loaded copy with the same seed, and requires the same result. So the turn itself is known to work with copies and seeds. It makes the copy after the players have given their orders, so it doesn't show that automatic players give the same orders on a copy. Step 3 tests that.

The seed comes last. With a fixed seed a failed turn fails again after loading, so failing must do no harm first.

### 1. The turn runs on a copy

- [ ] `PlayedGame` can make a copy of itself, in the way `UndoHistory` already does it: written as JSON and read again. With 10 races, 200 planets and 636 ship groups that takes about 5 ms (measured in turn 25).
- [ ] The opponents give their orders on the copy too, so that a failed turn takes these back as well.
- [ ] `PlayerTurn` replaces its game with the copy only when the turn has been played and its report is made. Until then the game and the orders that can be taken back stay as they are. Today `PlayerTurn.end()` forgets the orders before it makes the report.
- [ ] The app tests that keep the `GameContext` they started with ask for the running game after a turn instead. `AppTest` gets a method for it.

**Done when** nothing changes the old game after End turn. The report of the turn is made from the copy, because battles and news aren't saved.

### 2. A failed turn is told, and the player plays on

- [ ] If a turn fails, the error is logged with the turn number, and a `Message` over the map says that the turn couldn't be played and nothing has changed.
- [ ] The message also says that the player can try again, or change their orders first.
- [ ] `GameSessionState` saves the game on closing also after a failed turn, because it is whole. The flag `saveOnClose` is then only for leaving without saving.
- [ ] `GameSessionState` is given what plays the turns, instead of creating its `TurnRunner` itself, so that a test can use a turn that fails.
- [ ] Test with a turn that fails after its first phases: the game is as before, the orders can still be taken back, and the next turn can be played. The same if only the report fails.
- [ ] Remove "A turn runs on the live game" from the known gaps of the [UI plan](ui-plan.md), and correct "A turn changes the game in place" in [code-design.md](code-design.md), which says to save the game before each turn.

### 3. A seed for each turn

- [ ] `PlayedGame` keeps the seed of the game, and saves it. A new game gets the seed of its `GeneratedGame`.
- [ ] Games saved before there were seeds get a fixed one. The format number stays 1, because older versions don't look at the new fields.
- [ ] `PlayedGame` also keeps and saves how often the current turn has failed. Otherwise a turn that fails by an unlucky battle would fail for ever, whatever the player orders. The number is saved as soon as a turn fails, starts at 0 again when a turn has been played, and doesn't go back when the player takes back an order.
- [ ] The seed of a turn is worked out from the seed of the game, the turn number and the number of failures, in a class of its own. The numbers are mixed well, because `java.util.Random` starts alike for seeds that are close together.
- [ ] Each turn gets a `StandardTurn` with this seed. What makes the turn from the seed is passed in, so that tests can still use one that fails.
- [ ] The log of a failed turn names its seed.
- [ ] Test: a game and its saved and loaded copy, with automatic players giving orders on each, play the same turn with a battle in it. Another seed gives another battle. The IDs of ship groups aren't compared, because new groups get random ones.
- [ ] Test: after a failed turn the next try has another seed, also after taking back an order and after loading.
- [ ] Tick off "Safe and repeatable turns" in the [UI plan](ui-plan.md).

**Done when** the same save and orders always give the same turn, apart from the IDs of new ship groups. A mistake that doesn't depend on chance still fails at every try; the seed and the save are then enough to find it.

## Part B: Orders in core

### 4. Random orders for parts of groups

- [ ] `RandomOrders` in `full-game-test` also gives the seven `...PartOfGroup` orders, with possible and impossible numbers of ships. It has none of them today, so nothing would protect the next two steps. `KINDS_OF_ORDERS` goes from 32 to 39, and the number in the [problem list](problems.md) too.

### 5. Checking and carrying out are separate

- [ ] `Order` gets a `check(GameContext)` that refuses the order and changes nothing. `GameContext.give` calls it before `applyTo`, so no order can forget it. A refused order still counts as given.
- [ ] Orders move their checks there, a few at a time. Several of them, such as `SendShipGroup`, already have a method like it.
- [ ] Some checks are not in the orders but in what they change, such as `ShipGroups.split`, `ShipTypes.add` and `Sciences.add`. These get a method that only checks, like `ShipGroups.requireCanJoinFleet`, and still refuse by themselves.
- [ ] An order made of others, such as `UnloadFleet`, calls their `applyTo` directly and not through `give`. Its own `check` covers all they need.
- [ ] The core tests that expect `applyTo` to refuse, at least 21 places in 9 classes, use `GameContext.give` or `check` instead. What they expect stays the same.
- [ ] The check that ships belong to the race is written once, not in every order.

What is refused stays the same, and so do the messages, with one exception: ships of another race are always refused with an `IllegalArgumentException` that names the ships and not their ID. Today `LoadShipGroup` throws an `IllegalStateException`, and `SplitShipGroup`, `LeaveFleet`, `ScrapShipGroup` and `UpgradeShipGroup` print IDs. Update "Some refused orders print IDs" in the [UI plan](ui-plan.md).

The random orders of `full-game-test` check that a refused order changes nothing.

### 6. One class for a part of a group

- [ ] One class checks the order for the whole group and the split, splits the group and gives the order to the new part. The seven `...PartOfGroup` orders use it, or are replaced by it.
- [ ] `LoadPartOfGroup` needs care: it checks the load against the space of the part, not of the whole group.

If the seven are replaced, `RandomPlayer` can no longer count them by the name of their class, so step 4's count needs another way.

## Part C: Large states in the app

### 7. One open window at a time

- [ ] A class holds the windows that share the corner of the map, opens one in place of another and closes them. `StrategicUiState` uses it instead of naming all five in `back`, `closeLists` and the switch methods.

### 8. Planet view (optional)

- [ ] The orders of the planet view (`ShipOrders`, `FleetOrders`, `PlanetOrders`) move out of `PlanetViewState`, which then only draws the planet and shows its widgets.

This gains less than step 7: the methods are mostly one line each, and the new class still has to know the planet that is shown and tell the widgets about refusals.

## In every step

- `./gradlew :galaxy-app:test` passes. For part B also `./gradlew test`, because all modules use core.
- Parts B and C don't change what the player can do, or what tests expect, apart from the exceptions named in step 5.
- [code-design.md](code-design.md) is brought up to date where it names changed classes.

## Not part of this plan

- **A smaller `ShipGroups`** (407 lines, 44 public methods). It works and isn't slow. Moving the rules for fleets to `Fleets` would make the two depend on each other, because joining a fleet in hyperspace also changes the state of the group. Joining equal groups could move to a class of its own later.
- **JSON inside core's classes** (64 files). Separating it is much work for little gain.
- **Packages of core that use each other,** such as `galaxy` and `galaxy.context`. Changing it touches nearly every file.
- **A faster undo.** It writes the whole game before each order, but that takes less than 1 ms (measured, same game as in step 1).
- New features, see the [UI plan](ui-plan.md) and the [problem list](problems.md).
