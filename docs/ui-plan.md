# UI plan

_Updated 2026-12-29. This replaces the plan of 2026-12-26, whose first version of the UI is kept on the branch `ui-alpha`._

**Goal:** a playable single-player desktop game, shown as a 3D view of a 2D game. It is built one small step at a time. Each step can be run, and the maintainer reviews and commits it before the next one starts.

How the code is written is in [code-design.md](code-design.md), under "UI code in `galaxy-app`".

## Vision

- **Main menu:** continue game, new game, settings, exit. New game asks for the number of races and the planets per race. Continue and new game both lead to the strategic view.
- **Strategic view:** the map in 3D, with the planets in the xz plane. It can be dragged, turned, tilted and zoomed. The top menu is the only widget visible by default.
- **Top menu:** icons for planet list, create ship design, ship designs, ship groups, the report of the last turn, diplomacy and sciences. The planet list shows what planets make, so there is no icon for productions. The turn number and End turn are at its right end.
- **Planet info:** a click on a planet shows what is known about it. A double-click or "View planet" opens the planet view.
- **Planet view:** the planet from close up, with the ship groups there. Later the terrain shows how developed the planet is.
- **Ship design:** a view of its own, with a low-poly ship like a cigar or submarine that changes live with the parameters in its widgets.
- **Ship designs:** a view like ship design, with the list of designs in place of the fields.
- **Debug grid and arrows** are visible in every view, unless the player turns them off in the settings.

## Steps

Done:

- [x] **Main menu and new game options.**
- [x] **Strategic view** of a generated map, with camera and mouse control.
- [x] **Planet info widget.**
- [x] **Planet view,** with one ship for each ship group.
- [x] **Top menu, turn number and End turn.** Its icons open the lists and views described below.
- [x] **Ship design view:** the live ship, its parameters and how good it is with the player's tech levels. Impossible designs can't be saved. The ships at a planet look like their designs.
- [x] **Production:** the planet view lists what a planet of the player can make, with the amount for the next turn. A click chooses it. Ship designs can be built.
- [x] **Sending ships:** "Send..." in the planet view starts it for some or all ships of a group. The map then asks for the target, marks the planets within reach and says why others aren't. Ships on their way and their routes are on the map. A launch can be changed or cancelled until the turn ends.
- [x] **Loading and unloading ships:** in the planet view, for some or all ships of a group. Ships take as much colonists, capital or materials as there is and as fits. Unloading colonists at a free planet settles it.
- [x] **Ship designs:** a view with the list of designs, the chosen one as a ship, its parts and how good it is. "Copy..." starts a new design from it, and "Remove" deletes one that has no ships and isn't being built.
- [x] **Planet list:** a table over the map with the planets of the player, or all of them, and what each one makes in the next turn. A click on a line brings the planet to the middle of the map and opens its info.
- [x] **Ship groups:** a table over the map with all groups of the player: how many ships, their cargo, where they are, where they go and when they arrive. A click on a line brings the ships to the middle of the map. At a planet it also opens the planet's info, and "View planet" then has these ships chosen.
- [x] **Opponents:** automatic players control all other races and give their orders when the player ends the turn. They send scouts, settle, do research and attack, some earlier and some later. They only use what their race can see. There are no levels of difficulty.
- [x] **End of the game:** a message in the middle of the map says that the player has won or lost, or is out of the game while others play on. It names the winners and their share of the votes. The player can stay and look at the map, or go to the main menu.
- [x] **Saving and Continue game:** the game is saved after every turn, when the player goes to the main menu and when the window closes. There is one saved game, in `.galaxy-plus/game.json` in the user's home folder. New game says that it replaces it. If saving fails, a message on the map says what leaving would cost.
- [x] **Report of the last turn:** a list over the map with battles, bombings, arrivals, new colonies and races leaving. It shows what concerns the player, or everything. A click on a line brings the planet to the middle of the map. It opens by itself when the player lost ships or was bombed, not when they only shot down a scout. The last report is saved with the game; older ones aren't kept.
- [x] **Names:** the player can rename their planets in the planet view, and their ship designs in the list of designs. A name has at most 15 characters. A design that is being built keeps its name until the planet makes something else. Reports of earlier turns keep the old names.
- [x] **Joining ship groups:** a button in the list of ship groups joins all groups with the same ships at the same place. Ships are the same if their design, tech levels and cargo are.
- [x] **Ship upgrades:** the planet view shows the tech levels of the chosen ships, and what it costs the planet to raise one or all of them. Some or all ships of a group can be upgraded. If the planet's effort isn't enough, the levels shown are those the ships would get.
- [x] **Scrapping:** in the planet view, for some or all ships of a group, at any planet. The player is asked first, and sees what the planet gets and how many colonists would be lost.
- [x] **Undo:** takes back the orders of the current turn one by one, on the map and in the planet view. The button says which order is next. Not for turns that have ended, and not after Continue game.
- [x] **Fleets:** in the planet view, some or all ships of a group start a new fleet, join one at the same planet, or leave theirs. A fleet can be sent, renamed or broken up. It travels at the speed of its slowest ships, so all arrive together. "Whole fleet" makes the buttons send, load, unload, upgrade, scrap or give away all its ships at once, or join them to another fleet. Without it they are for ships of one group, and "Send..." takes these out of their fleet. As in OpenGS, a fleet can only be upgraded if all its ships get better. "Let them stay" is for the whole fleet. The list of ship groups shows who is in which fleet. The fleets of others are not shown.
- [x] **Gifts:** "Give..." in the planet view gives some or all ships of a group, or the whole fleet they are in, to another race. The other race gets them at once and isn't asked. The buttons show how the player treats each race. Automatic players don't react to gifts yet.
- [x] **Cargo routes:** "Cargo routes..." in the planet view shows where a planet sends colonists, capital, materials and empty ships every turn. The player chooses the target on the map, as for ships, and can end a route. The map shows the player's routes with an arrow, darker if the target is too far away for now.
- [x] **Sciences:** a list over the map with the player's sciences, the share of each tech and how many planets research them. The player creates one from a name and four numbers, or starts with a copy of another. Planets choose it in their production, like a single tech. A science can't be changed, and only be removed while no planet researches it, as in OpenGS.
- [x] **Diplomacy and votes:** a table over the map with the races in the game, their planets, their votes and the votes they received. The player declares war, guard or peace to the chosen race, or gives it their votes. As in OpenGS, the player doesn't see how others treat them, nor who voted for whom.
- [x] **Visibility:** the player sees what their race sees, by the rules of OpenGS. Planets they can't see are outlines with a number and a place, also if the player saw them earlier. Unknown ships are grey diamonds; the list of ship groups says when those that come to the player arrive, how fast they are and how heavy. News from places the player can't see is left out. When the game is over, or the player is out of it, everything is visible.
- [x] **Settings:** in the main menu, a dark or light theme, and whether the grid with its arrows and the statistics of the engine are visible. Each change counts at once and is kept in `.galaxy-plus/settings.json`. If that file is missing or damaged, the usual settings are used: dark, and everything visible.

Next, in a proposed order:

- [ ] **Opponents that react:** they are at war with everybody and vote for themselves, whatever the player does.
- [ ] **Safe and repeatable turns:** a turn runs on a copy of the game, which replaces the live game only if the turn succeeds. A failed turn then changes nothing, and the player can play on. Each turn has its own seed, worked out from the game's seed, the turn number and how often the turn has failed. All of these are saved, so the same game and orders always give the same turn, also after loading. See part A of the [overhaul plan](overhaul-plan.md).
- [x] **Faster automatic players:** with 10 races and 20 planets each, they need about 0.06 seconds per turn, and up to 0.08. It was 0.46 and up to 0.67, mostly for their search for targets. The window stands still meanwhile, but too briefly to need another thread.
- [ ] **Later:** 3D battle replay, terrain on planets, better graphics and sound.

## Known gaps

- **The report of a battle only counts ships.** The core records every shot, but there is no view for it yet. The shots aren't saved either, so they are gone after Continue game, and also after the first Undo of a turn. A battle replay needs this solved first.
- **A turn runs on the live game.** If it failed halfway, the game would be left half changed. The program then closes, and the saved game is the one from before the turn. See "Safe and repeatable turns".
- **Ships always load as much as they can.** There is no field for a smaller amount.
- **Upgrades always go to the highest level** the planet's effort allows. The player can't choose a lower one.
- **Some refused orders print IDs:** `ScrapShipGroup`, `SplitShipGroup`, `LeaveFleet`, `UpgradeShipGroup` and `StartProduction`. They are mostly about ships and planets of others, for which the app offers no orders.
