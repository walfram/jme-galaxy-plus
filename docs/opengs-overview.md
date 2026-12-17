# Open Galaxy Server (OGS): project overview

`opengs-code-r849-trunk` is the Java source of **Open Galaxy Server (OGS)**, a server for Galaxy Plus, a turn-based space strategy game played by email. The name suggests it is SVN trunk at revision 849. It has 312 Java files (about 32,000 lines), and the original files date from around 2007–2011.

_Written 2026-12-15 from reading the code; nothing was built or run._

This code is not part of the `jme-galaxy-plus` repository. Paths below are relative to the `opengs-code-r849-trunk` folder. The original project is on [SourceForge](https://sourceforge.net/projects/opengs/).

**How it works:** players email in commands and orders. The server processes them, generates turns on a schedule or on demand, and emails reports back.

## Programs

| Entry point | Purpose |
|---|---|
| `src/server/OGSserver.java` | The main server: mail, commands, scheduling and turns |
| `src/MapGen.java` | Standalone galaxy map generator |
| `src/BatSim.java` | Battle simulator that reports win and survival rates |
| `src/batconv.java` | Converts battle data between simulator formats |

## Source code (`src/`)

- **`objects/`**: the game model, mainly `Galaxy`, `Race`, `Planet`, `ShipGroup` and `Fleet`. It also covers battles, bombing, cargo, production, map shapes (torus, hexagonal, Möbius, Klein and others) and saving/loading.
- **`server/`**: admin and player commands, player orders, turn phases, victory conditions and race options.
- **`mapgen/`**: map generators such as standard, spiral, cluster, fractal, symmetric and team.
- **`report/`**: the sections of the turn reports sent to players.
- **`util/`**: scheduling, blacklist, name generators and XML helpers.
- **`extra/`**: optional rules, such as hyperbombs.

The design is plugin-like: `src/game.properties` and `src/server.properties` map names to Java classes. The rules, turn phases and commands can be changed largely through configuration.

The default turn phases, from `Galaxy.Phases` in `game.properties`:

```
QUIT1 QUIT2 TRANSFER JOIN FIGHT LOAD INTERCEPT MOVE JOIN FIGHT BOMB ENDUPGRADE PRODUCE UNLOAD JOIN WIN
```

## Other folders

- **`docs/`**: Russian manuals for the battle simulator and converter only.
- **`libs/`**: Jakarta Mail and Activation jars.
- **`classes/`, `out/`, `dist/`**: build output, including `dist/opengs.jar`.
- **`stuff/`**: small launchers for `batsim` and `batconv`.
- **`ini/`, `archive/`**: placeholders, with every file empty.

## Build and run scripts

- `build.sh`: builds `dist/opengs.jar` with Ant (the `opengs-jar` target in `build.xml`).
- `run.sh`: starts the server.
- `mapgen.sh`: runs the map generator with `mapgen.properties` and writes `generated.data`.

All three contain machine-specific paths and point to JDK 21.

## State of the local copy

- **Recent changes:** about 22 source files have been modified since 2025. The code now uses `jakarta.mail`.
- **Server setup is incomplete:** `ini/server.ini` and `ini/mail.ini` are empty, so there are no mail settings.
- **The last map generation produced nothing:** `generated.data` is 0 bytes. The likely cause is that `mapgen.properties` lists planet types 1–5 but never defines their sizes, resources or counts.
- **Almost no tests:** the only one is `src/objects/battle/BattleGroupTest.java`. JUnit isn't in `libs/`, and the Ant build skips tests.
