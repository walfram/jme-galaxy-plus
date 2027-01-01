# Code design

How the design rules apply in the active modules: `galaxy-app`, `galaxy-core`, `galaxy-battle`, `galaxy-players`, `map-generator`, `hex-grid`, `jme-shared`, `ship-designer` and `full-game-test`. It is about design, not formatting.

The rules in short: SOLID, composition first, immutable objects where possible, no getters or setters, no `null`, no static methods. The general rules are in the maintainer's personal `~/.claude/CLAUDE.md`, which is not in this repository. This file holds examples from the code and what is specific to this project.

Open design questions are listed in [problems.md](problems.md), under "Decisions to make". If you find code that doesn't follow the rules, add it there too.

## Good examples

- **Objects, not data holders:** `ShipGroups.launch()` checks and performs a transition itself, and `ShipGroup` calculates its own speed, attack and defence. Productions call `Planet.manufacture()` instead of doing the calculation with the planet's data.
- **Immutability:** coordinates, sizes, ship types, tech levels, cargo and ship group states are records. Only things that change during the game have state, such as `Planet`, `Race` and `ShipGroups`.
- **No null:** `Planet.owner()` is an `Optional`, a ship group without cargo holds `EmptyCargo`, and looking up an unknown race, planet or ship type throws an exception that names it.
- **Liskov substitution:** `Cargo.combinedWith()` returns an empty `Optional` for a different kind of cargo, so every kind keeps the same promise and none throws. `ShipGroup.load()` decides what to do about it.
- **Single responsibility:** each order, phase and production is its own small class. `BattleGenerator` only connects the steps of a battle: `BattleRaces`, `InvolvedRaces`, `BattleRounds` and `BattleOutcome`.
- **Open/closed:** a new `FleetKind` or `Phase` is a new class added to one list. `Cargo` is `sealed`, so a `switch` over its kinds needs no `default`.
- **Interface segregation:** `Phase`, `Industry`, `Population` and `Weighted` have one method each, and `Order` has two.
- **Dependency inversion:** `StandardTurn` can be given its phases, `ClassicGeneratedPlanets` its planet distribution, and `ShipGroupBuildProduction` gets only the ship groups, not the whole game.
- **Composition:** `CappedPopulation` wraps a population to add the planet's size as a limit. Outside `jme-shared` and `galaxy-app`, no class extends another.
- **Static methods:** only named factories such as `MapConfig.load()` are fine.

## Specific to this project

- **`GameContext` hides nothing:** it is a record that keeps all parts of a game together, such as the map, races, planets, ship groups and cargo routes. Each of those guards its own rules, so an interface in front of them would only repeat them. Its one action is `give`, the single place where a player's order enters the game. Reading a saved game is separate, in `JsonGameContext`.
- **A turn changes the game in place:** `Phase.execute(GameContext)` returns nothing, and orders and productions change the existing objects too, as in OpenGS. Small values such as `TechLevels` and `Materials` stay immutable. A phase that fails halfway leaves the state half changed, so save the game before each turn.
- **Domain classes read and write their own JSON:** the rules are tied to Jackson, and that is accepted.
  - Loading uses `JsonNode` constructors, with separate readers such as `JsonShipGroups` where parsing needs lookups or a choice of type.
  - Saving uses a `void serializeTo(ObjectNode target)` method on each object, so private state can be saved without getters. There is no shared `Serializable` interface; interfaces such as `Production` and `ShipGroupState` declare the method themselves.
  - Loading is strict: read numbers with `JsonNumber`, and lists and objects with `JsonChildren`, because Jackson quietly turns a wrong value into 0 or nothing. A field that older saves lack stays optional. An object checks its values in its constructor, never in a method that someone must remember to call afterwards: `ValidAmount` and `ValidVotes` throw when created with a wrong value, and the constructors of `Materials` and `Races` use them.
  - Small values read and write their own key: `new Size(planetJson)` reads `size` and `serializeTo` puts it back. `Materials` is the exception: `Planet` reads and writes its `materials`, because `Materials.serializeTo` writes a ship group's cargo. `CappedPopulation` and `CappedIndustry` write the keys that `PopulationOf` and `IndustryOf` read.
- **Real objects in tests:** build a real `Planet`, `Race` or `GameContext` rather than a mock; `Fixtures` has ready-made ones. A mocked planet has no owner, so it can't show that an order forgot to check it.
- **Rules don't depend on the UI:** `galaxy-core` and `galaxy-battle` must not depend on `jme-shared`. What the UI shows in advance is worked out by the same class of core that the order uses, such as `Salvage` and `JointUpgrade`, so that both always agree.
- **jMonkeyEngine and Lemur:** inheritance is fine and expected, for app states, widgets, geometries and controls. See [UI code in `galaxy-app`](#ui-code-in-galaxy-app).
- **Random numbers in battles:** battles must use them in the same order as OpenGS, so results can be compared. This explains some details in `Hunter`, `BattleShips` and `ArmedFirst` that look unnecessary. `BattleRegressionTest` fails if the order changes.

## UI code in `galaxy-app`

The code in `galaxy.plus` is the model for new UI code. Look at a similar class there before writing a new one.

### Packages

| Package | Contents |
|---|---|
| `galaxy.plus` | The app, and `GalaxyPlusInitState`, which prepares what every view needs |
| `menu` | The main menu, where the player starts a game or changes the settings |
| `game` | The game being played: its options, how it is generated, `GameSessionState`, which switches the views, and `TurnRunner`. It uses the four packages below, and none of them uses it |
| `game.command` | What the player can do in their turn, without jMonkeyEngine: `PlayerTurn` holds the game and takes orders back, and the commands, such as `FleetCommands`, turn what the player wants into orders. They don't refresh any view. `Views` is how a view asks for another one |
| `game.map` | The states of the map: what is drawn, camera, widgets and input, and the messages and choices shown over it, such as `MessageState` and `TargetState` |
| `game.closeup` | The states of the views close up, a planet and the ship designs, with their camera and input. `game.map` and `game.closeup` don't use each other |
| `game.input` | What the mouse does, for both of them: `ClickOrDrag`, `DoubleClick`, `PanelsAside`, `PanelUnderCursor` |
| `scene` | What is drawn in 3D, and the geometry behind it: `PlanetGeometry`, `ShipHull`, `CameraOrbit`. Also the grid and arrows of `DebugShapesState` |
| `settings` | What the player has chosen about the program: `PlayerSettings`, the file that keeps them, and `SettingsState`, which puts them into effect |
| `widgets` | Lemur panels that any view can use, such as `Window` and `ChoiceList`, and the controls that place them |
| `widgets.map`, `widgets.planet`, `widgets.design` | The panels of one view: the map, a planet, or the ship designs. They don't use each other |
| `saving` | The game in a file: `PlayedGame`, `SaveFile`, `Autosave`. It only uses `snapshot.report` |
| `snapshot` | What the player sees, as plain data without jMonkeyEngine or Lemur. The three packages below use it, but not each other |
| `snapshot.ships` | What the player can do with the ships at a planet, and what it costs or brings: `ShipGroupFacts`, `Shipyard`, `Scrapping` |
| `snapshot.draft` | What the player types, and whether it is allowed: `DesignDraft`, `ScienceDraft`, `TypedName` |
| `snapshot.report` | What happened in the last turn: `LastTurn`, `TurnReport` |

No two packages use each other. `scene` and `widgets` don't use `game` or `menu`, and `game` doesn't use `menu`: the menu starts a game, and hands over what is to happen when the player leaves it.

### App states

- **A view is an app state** that extends `BaseAppState`. Plain data for a view is called a snapshot, never a view.
- **One state, one job.** The map is made of `StrategicViewState` (what is drawn), `StrategicCameraState`, `StrategicUiState` (widgets) and `InputManagementState` (mouse and keys). A new view is split the same way where it needs these parts.
- **Build once, then attach and detach.** Nodes are fields. `initialize` fills them, `onEnable` attaches the root node, `onDisable` detaches it and `cleanup` empties it. A view that is hidden keeps everything as the player left it.
- **`show(...)` changes the content.** `PlanetViewState.show(galaxy, planetId)` keeps its nodes and widgets, and only replaces the planet and ships in them. `StrategicViewState.show(galaxy)` does the same after a turn.
- **`GameSessionState` switches between views.** It holds the states of each view as a list, and enables one list at a time. Views ask it to switch through the interface `Views`, and don't enable each other. They never look up `GameSessionState` itself.
- **After an order, a view asks for itself again,** such as `views.showPlanet(id)`. A view that is already open keeps its camera and panels, and only gets new content.
- **States that belong together are attached in `stateAttached`** and detached in `stateDetached`. Attached in `initialize`, they would start a frame later.
- **`onDisable` doesn't call other states.** When the program closes, they may already be gone.
- **Widgets that need the engine** are created in `initialize` and kept in an `Optional` field until then, never in a `null` one.
- **An empty lifecycle method says why** in a short comment, such as `// the camera belongs to the engine`.

### Widgets and scene objects

- **Extend the engine's class.** A widget is a `final` class that extends `Container`, `Button` or our `Window`, and an object in space extends `Geometry`. No builder classes that return a ready panel.
- **A widget knows nothing about the game.** Its constructor takes a `Runnable` for each thing the player can do, such as `new PlanetInfoWidget(onView, onClose)`, and `show(...)` takes what it displays. The state connects the two.
- **Text comes from the snapshot packages.** `PlanetFacts` and `ShipGroupFacts` turn data into lines, so wording and number formats are tested without the engine.
- **Position is a control:** `CentredControl`, `TopRightControl` and `TopBarControl` keep a panel in place, also when the window changes its size.
- **Looks belong in the theme.** Colours, margins and backgrounds are in `galaxy.groovy`, under an `ElementId`. See [lemur-themes.md](lemur-themes.md).
- **A list to choose from is a `ChoiceList`,** and one with several columns a `TableList`. Both keep their place when the content changes.
- **What can't be done is visible but disabled,** such as "Continue game" without a saved game.
- **Looking is not ordering.** A click on the map only shows something. An order that needs a target starts with a button, such as "Send...", and only then does a click on a planet choose it.
- **Keep the screen clean.** Only the top menu is visible on the map until the player asks for something. The exceptions are what they must not miss: lost ships or a bombed planet, a game that can't be saved, and the end of the game.

### Data and calculations

- **The UI reads snapshots, not the live game.** `GalaxySnapshot` and `PlanetSnapshot` are immutable records. Only `PlayerTurn` holds the `GameContext`, and the commands use it to give orders. Everything else keeps IDs, such as `PlanetId`.
- **Calculations are small records or classes of their own,** without app states: `CameraOrbit` returns a new orbit from `moved`, `turned` and `zoomed`, and `ClickOrDrag` and `DoubleClick` decide what a mouse movement means. They have unit tests.
- **Random numbers** for the UI come from `jme3utilities.math.noise.Generator`.

### Input

- **Lemur's `InputMapper` with one `FunctionId` group per view.** `onEnable` activates the group, `onDisable` deactivates it. Mappings are made only once, because the mapper outlives a game.
- **`MapClicks` decides what a click on the map means.** The input state only recognises it. A view in which clicks mean something else, such as `TargetState`, is a new implementation. `MessageState` wraps another one, so that Escape closes its message first.
- **Listeners are fields,** so that the same object can be removed again.

### Style

- **Names say what a thing is or does** in the words of the game: `PlanetGlobe`, `SelectionRing`, `endTurn()`. States end in `State`, widgets in `Widget`, controls in `Control`.
- **Numbers are named constants** at the top of the class, such as `ZOOM_PER_STEP`, with a comment where the value isn't obvious.
- **Comments explain why,** or what a caller must know. They don't repeat the code. Each class has one or two sentences about its job.
- **Methods are short,** and a class rarely has more than 100 lines. New files use tabs.

### Tests

- **The app tests run the real program without a window,** with real clicks and keys. There is a class for each view, such as `MapAppTest`, and they share the clicking and waiting of `AppTest`. Each new thing the player can do gets a test in one of them.
- How something looks is checked by running the app.
