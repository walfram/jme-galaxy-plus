# UI plan

_Proposed 2026-12-26. Nothing of it is built yet._

**Goal:** a playable single-player desktop game: start or load, look at the map, give orders, end the turn, read what happened, until someone wins. A thin version of that whole loop comes first, then more screens.

## What shapes the plan

- **The rules can already be played by code.** Every action is an `Order` given through `GameContext.give`, and a refused order throws a message saying why. A game can be played to a win.
- **Many of those messages aren't fit for players.** They print IDs as Java records, such as `Planet PlanetId[value=12] is too far from the planets of RaceId[value=Red]`.
- **Silent races are removed.** A race that never gives orders leaves in turn 7 and its planets explode, so a player who only presses End turn would lose the game that way.
- **The state changes in place.** `GameContext.serializeTo` is the only existing deep copy, and it leaves out battles, bombings and anything the UI needs to remember between turns.
- **There is no read side yet.** The core cannot enumerate all planets, a race's ship types or its sciences, and a planet's name cannot be read. A screen would otherwise have to reach into objects or repeat rule formulas.
- **Opponents exist only in tests.** `SimplePlayer` in `full-game-test` gives orders and finishes whole games. It is the starting point for `galaxy-players`. It reads the whole map, so it is not a fair opponent until visibility is added.
- **Reports are transient.** Battles and bombings are kept only for the current turn, `ClearReports` removes them when the next turn starts, and they are not saved. Arrivals, new colonies and races leaving are not recorded at all.
- **OpenGS hides information.** It tracks which planets each race can see and has a viewing distance of 30 (`Galaxy.MaxDistanceToView`). Our core has no visibility rules.
- **The dark and light themes are done**, see [lemur-themes.md](lemur-themes.md). The camera and picking code in `stash/v01` is a useful reference, but it uses the old model. A theme only affects elements built after it is selected, so a theme change has to rebuild the screens.

## Modules

| Module | Contents |
|---|---|
| `galaxy-app` (new) | The jMonkeyEngine app: screens, map, input. Also `GameSession`, `TurnRunner` and `PlayerView`, in a package without jMonkeyEngine code |
| `galaxy-players` (new) | `SimplePlayer` and its habits, moved out of the tests |
| `galaxy-core` | Queries for the screens and players, turn events, visibility rules, and readable messages for refused orders |

## Design

- **`GameSession` owns the live game.** It is the only code allowed to replace the current `GameContext`. It has no jMonkeyEngine code, so it can be tested without a window.
- **A command is a small class of its own**, one per kind of order, so `GameSession` doesn't grow a method for each. It holds IDs and values, never domain objects: it finds the present objects in the current game and builds the `Order`, which the session gives. Nothing keeps an `Order`, `Planet`, `Race` or `ShipGroup` across a command, because they belong to a game that an undo, a turn or a load replaces. The result is either success or the message of the refused order.
- **`PlayerView` is an immutable snapshot and the only input to screens.** Screens keep IDs for the selected planet or ship group and ask the session to act on them. Every fact a panel shows, including range, travel time and cost, comes from a core query through the view; the UI does not calculate rules.
- **Unavailable actions are explained in advance only for range and production choices.** For everything else the refusal message is enough, because checking in advance would repeat the checks inside each order.
- **Visibility rules belong to `galaxy-core`.** `PlayerView` applies them for the screens and `Surroundings` for the automatic players, so both see by the same rules.
- **Core queries answer questions, not expose state.** For example: all planets; a race's planets and ship groups; what a planet is producing; the ship types and sciences it has defined; a travel plan with distance, turns and arrival; the choices for production or ship design. They return records or read-only values, so formulas and their rounding stay in one place. "Read methods" means these queries, not a general getter for every field.
- **A turn is resolved on a copy.** The session is `editing`, `resolving` or `gameOver`. On End turn, `TurnRunner` gets a copy of the game, and on a worker thread gives the automatic players' orders and runs `StandardTurn`. The worker touches neither the live game nor the screen. On success, the new game is swapped in on the thread of the UI, which the session is given as an `Executor`. Orders, Undo and End turn are disabled while resolving.
- **A failed turn changes nothing.** The live game stays, the error is shown and logged, and the player is back to editing. The same orders would fail again, so the player can change them or save, rather than just retry.
- **Each turn has its own seed**, worked out from the game's seed and the turn number, and passed to `StandardTurn`. Only the game's seed has to be saved, and a turn can be repeated exactly.
- **End turn shows that the player is there.** It sets the countdown for silent races back, unless the player asked to quit. It must not call `Race.noteOrder`, which would also stop equal ship groups from joining by themselves. This needs a small addition to `Race`, and is a difference from OpenGS to note in [problems.md](problems.md).
- **Undo is only for orders in the turn being edited.** It restores everything from before the order, including the quit countdown, so `QuitGame` can be undone too. Nothing about the player's presence has to be kept, because End turn takes care of it. A refused order adds nothing to undo. Undo cannot cross End turn or a load. Selections whose IDs no longer exist are cleared.
- **A save is more than `GameContext`.** The envelope adds a format version, the human race and the game's seed. The theme and other preferences are kept separately. Saving writes a temporary file and replaces the autosave only when complete. A manual save is the same envelope under another name.
- **Reports are kept outside the game and its snapshots.** After a turn the session takes the reports from the new game. `GameContext.serializeTo` leaves out battles and bombings, so an undo would otherwise erase them; keeping them apart also keeps undo small. They are saved in one file per turn, as in OpenGS, because one battle of 4,327 shots took 870 KB as JSON. A compact form is an open item in [problems.md](problems.md).
- **History is recorded during the turn, not reconstructed by the UI.** A typed event log holds battles and bombings, arrivals, new colonies, ownership changes and races leaving. A failed attempt adds nothing to it. `PlayerView` is where events are filtered for the human player. Reports therefore need core work before they need a screen.
- **Screens are app states, but not every panel is a screen.** One `GameScreen` owns the map, its input and the HUD. Ship design, reports, races and settings are panels or modal overlays on that screen. Main menu, new game and load are separate screens. A panel that needs the map must not disable it.

## Main screen

```
┌ Turn 12 · Red · tech levels · votes ──────── Undo · Menu ┐
│ Planets │                                  │ Selected    │
│ Ships   │       Galaxy map                 │ planet or   │
│ Fleets  │       (3D, seen from above)      │ ship group  │
│         │                                  │ + orders    │
└ Reports · Ship design · Races ───────────────── End turn ┘
```

- The map is a top-down, zoomable view of the whole galaxy. Planets lie on a flat plane, sized by planet size and coloured by owner. Names appear when there is room. The shortest wrapped route is drawn across the edge, with a copy of its end at that edge so the route can be followed and clicked.
- **Looking is not ordering.** A click only selects and inspects. An action button such as Send ships starts an explicit targeting mode; valid planets are highlighted, the others are dimmed, and a preview shows travel time. Clicking a target gives the order. Escape or a right-click cancels. Sending can then never happen by clicking the wrong planet while browsing.
- The HUD always says which race the player controls and whether it is editing or waiting. During resolution the controls are disabled and a small busy message is shown. A refused order leaves the game unchanged and shows its message beside the action, with the selection kept.
- If the player's race leaves the game while others play on, a defeat message says so and offers to go on watching or to start again.

## Steps

Each step ends with something that can be run.

- [ ] **1. See a game.** Core queries, `galaxy-app`, `PlayerView`, the theme, a movable and zoomable map with selection, and a read-only planet panel. For now New game is one fixed generated game with a fixed race as the player; the full menu waits. Ends: launch straight into a game and inspect any planet.
- [ ] **2. Play a turn.** `GameSession`, `TurnRunner`, `galaxy-players`, production of capital, materials and technology research, background resolution with automatic orders, input lock, readable refusal messages, presence on End turn, and basic win and defeat messages. Ends: set production and end turns against the automatic players. This is the first complete loop.
- [ ] **3. Undo and resume.** Undo, the save envelope, autosave after each turn and Load latest. Ends: undo an order, close the app, reopen it, load the autosave and carry on.
- [ ] **4. Ships and a winnable game.** Ship design with live values, then build, send, split, load and unload. This includes refusing impossible designs, an open item in [problems.md](problems.md). A plain list of the turn's battles and bombings, which the core already records, explains why ships are gone. Ends: design a ship, build it, send it, land colonists or take planets, and win.
- [ ] **5. Reports.** Turn events in the core, the report history in saves, then the Reports screen for battles, bombings, arrivals, new colonies, losses and races leaving. Add the victory and defeat screens too. Ends: every turn can be explained, and the explanation survives save and load.
- [ ] **6. Menus.** New game with `GameOptions` (races, seed, victory condition), save slots, loading any save, and theme choice. New game and Load latest already exist in small form.
- [ ] **7. Remaining orders.** Custom sciences and upgrades, diplomacy and votes, fleets, cargo routes, gifts, scrapping and names.
- [ ] **8. Visibility**, with rules in the core, checked against OpenGS. Both `PlayerView` and the automatic players use them before this step is called done.
- [ ] **9. Later.** 3D battle replay in its own module, and better graphics and sound.

**Tests:** unit tests for core queries, `GameSession`, `PlayerView` and `TurnRunner`: a refused order, undo (also of `QuitGame`, and with reports kept), a failed turn, ending many turns without orders, input during resolution, save and load, and recovery. An automatic player plays whole games through the session, and the same game, orders and turn seed must play the same before and after a save. Interaction choices (selection, targeting mode, undo availability) live in a plain controller so they are tested without a window. Panels contain as little logic as possible; the screens themselves are checked by running the app.

## Choices made in this plan

These are proposals until the maintainer confirms them.

- **The whole map is visible until step 8.** This gets the game playable sooner, but early games are easier than they should be. The automatic players can read it too.
- **One person against automatic players.** Several people taking turns on one computer could be added later through `GameSession`.
- **Lemur, not another UI library**, since the themes are already built for it.
- **Undo never crosses End turn.** It is a convenience for fixing orders, not a way to replay a turn.
- **Ending a turn counts as being there.** A race of a person at the screen is never removed for silence, unlike in OpenGS, where turns run on a schedule.
- **A failed turn changes nothing.** The previous turn's state is kept and the player can change the orders or save. This is safer than showing a half-played turn and is why a copy is required.
