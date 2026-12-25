# Open Galaxy Server (OGS): project overview

`opengs-code-r849-trunk` is the Java source of **Open Galaxy Server (OGS)**, a server for Galaxy Plus, a turn-based space strategy game played by email. The name suggests it is SVN trunk at revision 849. It has 311 Java files (about 32,000 lines); most files date from 2007–2011. The creator was Sergey B. Zalozhnikov and the last maintainer Serhiy Storchaka (see `AUTHORS`). The licence is GPL (`COPYING`).

_First written 2026-12-15 and checked again 2026-12-21, from reading the code. Since then, some of its rule classes have been compiled and run, to compare them with ours._

This code is not part of the `jme-galaxy-plus` repository. Keep it next to it, in `../opengs-code-r849-trunk`. Paths below are relative to that folder. The original project is on [SourceForge](https://sourceforge.net/projects/opengs/).

**How it works:** players email in commands and orders. The server processes them, generates turns on a schedule or on demand, and emails reports back. There is no client: the "UI" is the text of the orders and the reports.

## Top-level files

| Path | What it is |
|---|---|
| `src/` | All source code and the two configuration files |
| `build.xml`, `build.properties` | Ant build. Targets `opengs-jar`, `batsim-jar` and `mapgen-jar` |
| `docs/batsim.html`, `docs/batconv.html` | Russian manuals for the battle simulator and converter; the only documentation |
| `stuff/` | Launch scripts (`.cmd` and shell) for `batsim` and `batconv` |
| `INSTALL.ru` | Russian dependency list: JDK 1.6+, Ant 1.7+, JavaMail 1.4+ |
| `AUTHORS`, `COPYING` | Authors and GPL licence |

## Programs

| Entry point | Purpose |
|---|---|
| `src/server/OGSserver.java` | The main server: mail, commands, scheduling and turns |
| `src/MapGen.java` | Standalone galaxy map generator |
| `src/BatSim.java` | Battle simulator that reports win and survival rates |
| `src/batconv.java` | Converts battle data between simulator formats |

## Configuration: the plugin design

Most behaviour is chosen by name in two property files, which map names to Java classes. Rules, phases, orders and commands can be swapped largely without code changes.

- **`src/game.properties`**: game rules. Map geometry (`objects.geom.ToroidalMapGeometry` by default), cargo types, production types, report sections, order letters, turn phases, research model (`LinearResearch`), battle generator (`StandartBattleGenerator`), bombing generator (`DGBombingGenerator`), tech costs (5000 each), population growth `Galaxy.PIP=8.0` (percent), `MaxDistanceToSend=40`, `MaxDistanceToView=30`, quitting after 10 silent turns.
- **`src/server.properties`**: server commands for users and admins, mapped to `server.commands.*`.
- **`mapgen.properties`**: input for the map generator (planet types, sizes, resources, distances). **It is not in this copy**, so `PlanetType` has no values to read.

The default turn, from `Galaxy.Phases`:

```
QUIT1 QUIT2 TRANSFER JOIN FIGHT LOAD INTERCEPT MOVE JOIN FIGHT BOMB ENDUPGRADE PRODUCE UNLOAD JOIN WIN
```

Order letters (`Order.Command.*`): `A` peace, `B` break group or fleet, `C` deferred order, `D` define ship type, `G` gift ships, `H` define science, `J` join groups, `K` scrap to capital, `L` load, `N` name planet, `O` race options, `P` production, `Q` quit, `R` route, `S` send, `T` rename ship type, `U` unload, `V` vote, `W` war, `X` upgrade, `Z` report, `?` help.

## Source code (`src/`)

| Package | Files / lines | What is in it |
|---|---|---|
| `objects/` | 19 / 4,300 | The game model: `Galaxy` (whole state, turn loop, loading), `Race`, `Planet`, `ShipType`, `ShipGroup`, `Fleet`, `TechBlock` (the four tech levels), `Species`, `Team`, `Position`, `GalaxyConstants` |
| `objects/battle/` | 11 / 1,230 | Combat: `StandartBattleGenerator` (rounds, target choice), `BattleGroup` (attack and defence per group), `Shot`, `Battle` (protocol), filters `Capture`, `Containers`, `Splinters` |
| `objects/bombing/` | 9 / 450 | Bombing planets after battle; several generators, `DGBombingGenerator` is the default |
| `objects/cargo/` | 5 / 290 | Cargo types `COL` (colonists), `CAP` (capital), `MAT` (materials), `EMP` (empty) |
| `objects/production/` | 29 / 1,380 | What planets produce: `CAP_`, `MAT_`, `Ship_`, tech (`Drive_`, `Weapons_`, `Shields_`, `Cargo_`), `Science_`, research curves (`Linear`, `Square`, `Exponential`), and optional extras (terraforming, cloning, medicine, moving planets) |
| `objects/geom/` | 9 / 680 | Map shapes: plain, toroidal, cylinder, circle, hexagonal, Möbius, Klein. Each defines distance and wrap-around |
| `objects/io/` | 4 / 2,330 | Saving and loading: XML (`XmlGalaxyInput/Output`) and an older text format |
| `objects/util/` | 8 / 980 | Game info, player addresses, server lock |
| `server/` | 8 / 2,160 | `OGSserver` (main loop), mail (`MailFactory`, `MailAuthenticator`), `Session` |
| `server/commands/` | 49 / 4,610 | Mail commands: create, join, generate turn, report, schedule, messaging, admin |
| `server/order/` | 35 / 2,430 | Player orders inside a turn, one class per order (see the letters above) |
| `server/phase/` | 18 / 940 | Turn phases, one class each (see below) |
| `server/finish/` | 10 / 340 | Victory conditions: sole, alliance, team, election, limited or random turn count |
| `server/options/` | 9 / 530 | Per-race settings: address, password, report sections, encoding |
| `server/actions/` | 6 / 540 | Scheduled actions: create game, send invitations, statistics |
| `report/` | 29 / 2,560 | Turn report sections, one class per section letter in `Report.Parameter.*` |
| `mapgen/` | 17 / 1,650 | Map generators: standard, spiral, cluster, fractal, symmetric, team, Milky Way and others. `AbstractMapGenerator` and `PlanetType` read `mapgen.properties` |
| `util/` | 29 / 3,170 | Scheduling and holidays, blacklist, planet name generators, XML and Base64 helpers |
| `extra/` | 4 / 230 | Optional rules: hyperbombs, nonlinear experience |

## Where to find each rule

These are the places to check before implementing or changing a rule in `jme-galaxy-plus`.

| Rule | Where |
|---|---|
| Constants (ship base speed 20, cargo magic 20, defence base mass 30, colonist packing 8, and others) | `objects/GalaxyConstants.java` |
| Ship mass: `drive + weapons·(attacks+1)/2 + shields + cargo` | `ShipType.mass()`, `weaponsMass()` |
| Speed: `20 · driveTech · drive / mass`, where mass includes `cargo / cargoTech` | `ShipGroup.getShipSpeed()`, `getShipMass()` |
| Cargo capacity: `cargoTech · (cargo + cargo²/20)` per ship | `ShipGroup.getShipCapacity()` |
| Loading and unloading | `ShipGroup.load()`, `unload()`; orders `LoadShips`, `UnloadShips`; phases `LoadPhase`, `UnloadPhase` |
| Movement: distance falls by speed each turn, arrival below a small limit | `ShipGroup.move()`, `server/phase/MovePhase.java` |
| Distance and wrap-around | `objects/geom/*MapGeometry.distance()` |
| Upgrade cost | `ShipType.costToUpgrade()`; orders `UpgradeShips*`; `EndUpgradePhase` |
| Production order: steps 1 to 6 on every owned planet, then effort reset and tech caps per species | `server/phase/ProducePhase.java` |
| Sending range | `Galaxy.canSendTo()` |
| Fleets | `objects/Fleet.java`; orders `JoinGroups`, `BreakGroupOrFleet`, `SendShips` |
| Gifts and scrapping | orders `GiftShips` and `ScrapShipsToCapitals`; `TransferPhase` |
| Cargo routes | order `SetRoute`; phases `LoadPhase`, `UnloadPhase` |
| Leaving the game | `QuitBySleepPhase`, `QuitByLostAllPhase`; order `QuitGame` |
| Capital, materials, ships, tech | `objects/production/CAP_Production`, `MAT_Production`, `Ship_Production`, `Technology_Production` and its subclasses |
| Population growth: `pop · PIP / 100`, PIP 8 by default. `pop` counts only up to the planet's size (`Planet.getPopulation()`), so colonists above it don't add to growth | `AbstractProduction.production6()` |
| Research | `LinearResearch.research()` (level + effort), `Science_Production` for mixed research |
| Combat values, as logarithms with base 4: offence `log(weaponsTech · weapons)`, defence `log(shieldsTech · shields · (30/mass)^(1/3))` | `objects/battle/BattleGroup.java` |
| Hit chance, with `excess = offence - defence`: at -1 or less a shot never destroys its target, at 1 or more it always does, and in between the chance is `(excess + 1) / 2` | `BattleGroup.fire()` |
| Rounds, targets, stalemate | `objects/battle/StandartBattleGenerator.java` (`generate()`, `seekTarget()`) |
| Bombing and capture | `objects/bombing/DGBombingGenerator.java`, `objects/battle/Capture.java` |
| Diplomacy | `Race.atWar()`, `getDiplomacyState()`; orders `Set*DiplomacyState` |
| Map generation | `mapgen/StandardMapGenerator.java`, `AbstractMapGenerator.java`, `PlanetType.java` |
| Victory | `server/finish/*`, `CheckVictoryPhase` |

## State of the local copy

As of 2026-12-21, the copy on this machine is a clean checkout:

- **It won't build as it is.** It uses `javax.mail` and needs the old JavaMail jar, which isn't included. Single rule classes, such as those in `objects/`, `server/order/` and `server/phase/`, do compile with `javac -sourcepath src`, which is enough to compare rules.
- **It has no tests.**
- **Map generation can't run.** `mapgen.properties` is missing, and nothing in the source supplies planet sizes, resources, counts or distances.

None of this matters for reading the rules, which is what `jme-galaxy-plus` uses the code for.
