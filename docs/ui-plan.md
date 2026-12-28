# UI plan

_Updated 2026-12-28. This replaces the plan of 2026-12-26, whose first version of the UI is kept on the branch `ui-alpha`._

**Goal:** a playable single-player desktop game, shown as a 3D view of a 2D game. It is built one small step at a time. Each step can be run, and the maintainer reviews and commits it before the next one starts.

How the code is written is in [code-design.md](code-design.md), under "UI code in `galaxy-app`".

## Vision

- **Main menu:** continue game, new game, settings, exit. New game asks for the number of races and the planets per race. Continue and new game both lead to the strategic view.
- **Strategic view:** the map in 3D, with the planets in the xz plane. It can be dragged, turned, tilted and zoomed. The top menu is the only widget visible by default.
- **Top menu:** icons for planet list, create ship design, ship designs, ship groups and active productions. The turn number and End turn are at its right end.
- **Planet info:** a click on a planet shows what is known about it. A double-click or "View planet" opens the planet view.
- **Planet view:** the planet from close up, with the ship groups there. Later the terrain shows how developed the planet is.
- **Ship design:** a view of its own, with a low-poly ship like a cigar or submarine that changes live with the parameters in its widgets.
- **Debug grid and arrows** are visible in every view for now.

## Steps

Done:

- [x] **Main menu and new game options.** Continue game and Settings are disabled.
- [x] **Strategic view** of a generated map, with camera and mouse control.
- [x] **Planet info widget.**
- [x] **Planet view,** with one ship for each ship group. All ships look the same.
- [x] **Top menu, turn number and End turn.** The icons are disabled until there is something to open. Turns run without orders.

Next:

- [ ] **Ship design view:** the live ship and its parameters, with mass, speed, attack and defence calculated by the core. Impossible designs are refused, an open item in [problems.md](problems.md).

After that, in a proposed order:

- [ ] **Ship designs:** the list behind its icon.
- [ ] **Orders:** choose what a planet produces, and show why an order was refused.
- [ ] **Planet list, ship groups and active productions.** Active productions could also be a column of the planet list.
- [ ] **Sending ships,** then splitting, loading and unloading. Ships in flight appear on the map.
- [ ] **Opponents:** automatic players give orders at the end of the turn.
- [ ] **Saving and Continue game,** with an autosave after each turn. Undo for orders of the current turn.
- [ ] **End of the game:** messages for winning, losing and being out of the game.
- [ ] **Reports:** battles, bombings, arrivals, new colonies and races leaving.
- [ ] **Settings,** such as the theme.
- [ ] **Remaining orders:** sciences, upgrades, diplomacy and votes, fleets, cargo routes, gifts, scrapping and names.
- [ ] **Visibility:** what a race can see, with rules in the core checked against OpenGS.
- [ ] **Later:** 3D battle replay, terrain on planets, better graphics and sound.

## Known gaps

- **The other races do nothing,** because nobody gives orders for them.
- **`TurnRunner` calls `Race.noteOrder` for every race,** so that silent races aren't removed. As a side effect, equal ship groups don't join by themselves. This has to change before ships can be built; see [problems.md](problems.md).
- **A turn runs on the live game,** on the thread that draws. If it failed halfway, the game would be left half changed.
- **Escape on the map ends the game without asking,** and it can't be saved.
- **The whole map is visible** to the player.

## What to borrow from `ui-alpha`

The first version is not the model for structure or looks, but these parts don't depend on jMonkeyEngine and can be taken over when a step needs them:

- `session`: saving, autosave, undo and playing a turn
- `view`: figures of a ship design, texts for ship groups, how a game ended
- `galaxy-players`: the automatic players, moved out of the tests
- Core additions: `DesignRules`, `Race.noteSignOfLife`, and queries for productions and travel

## Ideas for later steps

These come from the first plan. They are proposals to look at again when their step comes, not decisions.

- **A turn runs on a copy of the game** and on another thread. The copy replaces the live game only if the turn succeeds, so a failed turn changes nothing.
- **Each turn has its own seed,** worked out from the game's seed and the turn number, so a turn can be repeated exactly.
- **End turn shows that the player is there,** so their race is never removed for silence. This differs from OpenGS, where turns run on a schedule.
- **Undo never crosses End turn.** It is for fixing orders, not for replaying a turn.
- **A save holds more than the game:** also a format version, the player's race and the seed. It is written to a temporary file first.
- **Reports are recorded during the turn,** not worked out afterwards by the UI, and are kept apart from the game. Battles and bombings are only kept for the current turn so far.
- **Refused orders need readable messages.** Many now print IDs such as `PlanetId[value=12]`.
- **Looking is not ordering.** Sending ships starts with a button, and only then does a click on a planet choose the target.
- **Automatic players and the person see by the same rules** once there is visibility.
