# Battle rounds, battle report and BattleSimulatorApp: plan

Status: **done**. Steps 1–7 are implemented; what remains is under "Later".

Where the code differs from the first draft of this plan:

- Fleet groups get readable, fixed ids such as `Red-17` (race and number in the fleet) instead of random UUIDs, so the same config gives an identical report, and saved reports are easy to read.
- `GroupState` also holds each ship's `mass`, for the mass columns of the races table, as in BatSim.
- `race.<name>.peace` is one-way, as in the game. A race only watches when peace goes both ways with everyone present.
- A custom config that sets `races` drops the bundled `race.*` settings, so bundled races can't leak into it.
- The protocol prints identical lines in a row once, with a count such as `(x12)`. OpenGS prints each shot on its own line, which is hundreds of thousands of lines for a big battle.
- The bundled config prints the protocol at `HITS`, to keep the default output readable; OpenGS's default is `MISSES`.
- The work is in `BattleSimulation` (config in, report and text out), so it can be tested; `BattleSimulatorApp` only handles arguments, printing and saving.

- `generate()` always returns a `BattleReport`; one with 0 rounds means no battle took place, and every race is then a witness. This keeps "no battle" printable and replayable like any other battle, instead of an empty `Optional`.
- The generator takes a `long seed` and uses `java.util.Random`, as OpenGS does, so the same seed draws the same numbers in the same order.
- Survivors come from a separate `Survivors(fleets, report)`, which matches groups by `ShipGroupId`. The generator no longer changes or returns ship groups.
- `ShipGroup.techLevels()` was added in `galaxy-core`, for the tech columns of the report.

Reference: OpenGS `src/objects/battle/StandartBattleGenerator.java`, `BattleRace.java`, `BattleGroup.java`, `Battle.java`, `Shot.java`, `ShipGroupState.java`, `src/report/BattlesParameter*.java` and `src/BatSim.java`.

## Goals

1. **Rounds and report.** A battle runs in rounds, as in OpenGS, and returns a report that can be reviewed and analyzed later.
2. **BattleSimulatorApp.** A console app like `MapGeneratorApp`. A config file picks the races and each race's fleet. The app prints statistics and the battle details in OpenGS's report format.

## How OpenGS runs a battle (what we copy)

- **Who fights.** A race fights only if it has ships at the planet and is armed. Race A treats B as an enemy if A is at war with B, or if B is armed and at war with A. A race that is present but has no enemies and is nobody's enemy stays out of the battle. It is a *witness*: it still appears in the report, marked `Out_Battle`.
- **Does a battle start at all** (`prepareBattle`). It starts only if at least one race could destroy at least one enemy ship: its max offence + 1 > the enemy's min defence. Otherwise nothing happens and there is no report.
- **Rounds.** At the start of each round, every surviving armed *ship* (not group) is reloaded. Within the round, ships are drawn at random from all races' unfired ships, so every armed ship fires exactly once per round.
- **A ship's turn.** It fires all its guns. Each shot targets a random enemy *ship*, weighted by ship count across all enemy races, including ships it can't hurt. The result is one of `ALWAYSSHIELDS` (excess ≤ −1), `DESTROYED` (excess ≥ 1, or a roll), or `SHIELDS` (a failed roll). A destroyed ship is removed at once and doesn't fire later in that round.
- **Retiring.** Before it fires, a ship checks whether any enemy group is still weak enough to hurt (`seekTarget`). If not, it is removed from the attackers for good. It can still be shot.
- **End.** The battle ends when a round starts with no attackers left. That covers both a win and a stalemate.
- **Report** (`Battle`). It holds the planet, the phase, a `ShipGroupState` per group (copy of the group, count before, count left, in or out of battle) and a list of `Shot`s. Each shot is the hunter type, the target type, the result and a count. Identical shots in a row are merged into one entry.
- **Protocol level** per race: `OFF`, `HITS`, `MISSES` (default) or `ALL`. `MISSES` hides `ALWAYSSHIELDS` shots. The record is capped (`MaxShieldsShots` 200,000; `MaxAlwaysShieldsShots` 100,000).

## Part 1: engine (`galaxy-battle`)

### Later use: replay in a jME scene

The battle result will later drive a 3D replay. That puts these requirements on the data the engine returns:

- **A full event log, in order.** The engine keeps every shot. Merging identical shots, filtering by protocol level and capping the record become ways of *presenting* the log as text; the stored data is never changed by them. OpenGS can merge and filter while recording because it only ever prints text.
- **Groups, not types.** OpenGS's `Shot` names only the hunter and target *types*. Two groups of one type (different tech levels, different cargo) can't be told apart, so a replay couldn't tell which model fires or explodes. Each event refers to groups by a short index into the report's group list. The index also gives the `ShipGroupId`.
- **Volleys.** One ship firing all its guns is one event, a `Volley`, with its list of shots. A replay animates one ship's salvo; the text report expands it into one line per shot.
- **Rounds** as explicit boundaries, so the replay can pace them.
- **Which ship, not only which group?** Inside a group ships are identical, and the engine doesn't track them one by one, just as OpenGS doesn't. The replay assigns models to ships itself, for example "the next living ship in the group". The engine doesn't need slot numbers.
- **Compact and serializable.** A big battle can have hundreds of thousands of shots, so events are small records of `int`s and enums. A `BattleReport` can be saved to JSON with Jackson, which the module already uses, and loaded back. That covers "review it later" and lets the replay read a saved battle.
- **Pure data.** `galaxy-battle` stays free of jME and UI code, as `CLAUDE.md` requires. The replay belongs in a module that depends on `galaxy-battle`, never the other way round.
- **Reproducible.** The same fleets and seed always give the same report, so a battle can also be re-run instead of loaded.

Nothing here changes how a battle is *fought*: only what is recorded and how.

### New model (package `galaxy.battle.report`)

| Type | Holds |
|---|---|
| `ShotResult` enum | `ALWAYS_SHIELDS`, `SHIELDS`, `DESTROYED`, and the lowest `ProtocolLevel` that shows each |
| `ProtocolLevel` enum | `OFF`, `HITS`, `MISSES`, `ALL`; `shows(ShotResult)`. Used only when printing. |
| `BattleSide` record | a race, whether it fought or only watched, and its groups' indexes |
| `GroupState` record | `index`, the `ShipGroup` as it was before, `before`, `left`, `inBattle` |
| `Shot` record | `target` (group index), `result` |
| `Volley` record | `round`, `attacker` (group index), `List<Shot>` |
| `BattleReport` | `seed`, `rounds`, `List<BattleSide>`, `List<GroupState>`, `List<Volley>`, plus derived queries: `fighters()`, `witnesses()`, `winners()`, `stalemate()`, `survivors()`, `shotsTotal()`, `hits()`; JSON save and load |

Compared with OpenGS, the report adds groups instead of types, volleys, the round of each volley, and the round count.

### Generator

- `BattleGenerator(Map<Race, Collection<ShipGroup>> fleets, RandomGenerator random)`. The seed is passed in, which fixes the problems.md item "The random seed is always 1337".
- `BattleReport generate()`. A report with 0 rounds means no battle started. The full log is always recorded; the protocol level only matters when printing.
- Rewrite the loop to follow `StandartBattleGenerator.generate` closely: one `BattleGroup` per `ShipGroup` with a `left` counter, plus a per-race ship array (armed ships first) for weighted draws. This replaces the current one-`BattleGroup`-per-ship model (`BattleGroupsOf`). Keeping the OpenGS shape is what will let us compare our results with `BatSim`.
- `BattleGroup.attack(...)` returns `ShotResult` instead of `boolean`.
- Enemies come from `Race.statusWith` (default `WAR`), which fixes the problems.md item "Diplomacy is ignored".
- Remove what the rewrite makes unused: `Attackers`, `BattleCheck`, `RandomAttacker`, `Targets`, `MaxOffence`, `MinDefence`, `BattleGroupsOf`, `Cached` (if nothing else needs it).
- Logging: `info` for start and end, `debug` per round, `trace` per shot.

### Tests

- Existing `BattleSimTest` cases, adapted to `BattleReport`.
- From problems.md: **barrel against stone** (calibre 29.5 sometimes destroys the stone, calibre 20 never), **many guns, few targets** (more than one shot per round).
- Rounds: every armed ship fires once per round; a destroyed ship doesn't fire later in the round.
- Witness: a race at peace with everyone appears as `Out_Battle`, and its ships are untouched.
- Report: `before`/`left` counts that add up to the shots marked `DESTROYED`; every volley's attacker was alive when it fired; no shot targets a group that was already empty.
- Text protocol: merging of identical lines and filtering by level.
- Same seed gives the same report; a report survives a JSON save and load unchanged.

### problems.md

Tick off: no rounds, no battle report, fixed seed, diplomacy ignored. The cargo item stays open.

## Part 2: `BattleSimulatorApp`

### Where

`galaxy-battle` gets the `application` plugin, main class `galaxy.battle.app.BattleSimulatorApp`, run with `./gradlew :galaxy-battle:run --args="my-battle.properties"`. It keeps no dependency on `shared`.

The fleet generators move from `src/test` to `src/main`, package `galaxy.battle.fleet`, behind one interface:

```java
public interface FleetKind {
    String name();                                   // "system", "drones", ...
    Collection<ShipGroup> generate(Race race, RandomGenerator random);
}
```

Initial kinds: `system` (today's `RandomSystemFleet`), `drones` (`RandomDronesFleet`) and `armed-drones` (new: cheap drones with one small gun). Adding a kind means adding a class and one registry line.

### Config

Same approach as `MapConfig`: a bundled `battle.properties` with a custom file laid over it.

```properties
seed=1337
races=Red, Green, Blue, Yellow

race.Red.fleet=system
race.Green.fleet=drones
race.Blue.fleet=armed-drones
race.Yellow.fleet=system

# optional diplomacy; everyone is at war by default
race.Yellow.peace=Red, Green, Blue

# OFF | HITS | MISSES | ALL
protocol=MISSES
```

- Race names are free text, separated by commas, and trimmed.
- Each race's fleet is seeded from `seed` and the race name, so a race's fleet doesn't change when another race is added.
- Errors (unknown fleet kind, `race.X.*` for a race that isn't listed, fewer than 2 races) fail with a clear message, as `MapConfig` does.

### Output

Logged through `info`, like `MapGeneratorApp`:

```
Config: battle.properties (built-in), then my-battle.properties
Seed: 1337

Battle statistics
  Rounds                 12
  Ships involved        731   (in battle 512, witnesses 219)
  Shots fired         4,820   hits 498, shields 3,104, always shields 1,218
  Result               Red wins
  Witnesses            Yellow

Races
  Race     Fleet         Groups  Ships  Lost  Left  Mass before  Mass left  State
  Red      system            78    256   140   116      ...        ...     In_Battle
  ...

Battle at Unidentified_Planet

Red Groups
   #  T               D     W     S     C   T   Q     L
  12  barrel-mk1   1.00  1.00  1.00  1.00   -   0     7  In_Battle
  ...

Battle Protocol

Round 1
Red barrel-mk1 fires on Green drone-mk-2 : Destroyed
...
```

- The statistics block and the races table are new.
- The group tables and the protocol copy OpenGS's layout (`# T D W S C T Q L` + state). The only change is a `Round N` heading in the protocol.
- When no battle starts, the app prints why (no armed ships, or no one can hurt anyone) and the races table with everyone as witnesses.

## Order of work

1. ✅ Model types (`ShotResult`, `ProtocolLevel`, `BattleSide`, `GroupState`, `Shot`, `Volley`, `BattleReport`) with unit tests, including JSON save and load.
2. ✅ Rewrite `BattleGenerator` with rounds, diplomacy and an injected random generator; adapt and add tests.
3. ✅ Move fleets to `galaxy.battle.fleet` behind `FleetKind`; add `armed-drones`.
4. ✅ `BattleConfig` and its tests.
5. ✅ Report text (`BattleStatistics`, `BattleGroupTables`, `BattleProtocol`, all returning `List<String>`, as `MapStatistics` does) with tests.
6. ✅ `BattleSimulatorApp`, `application` plugin, bundled `battle.properties`, README section.
7. ✅ Update problems.md.

## Later (not in this plan)

- BatSim's repeat mode: run N battles with different seeds and print averages (ships left, mass left, % of battles survived per race).
- Fleets read from a file in BatSim's text format (`Race Ships` / `Race Groups` sections), for exact comparisons with OpenGS.
- Capture, splinters and containers filters.
- Hooking the generator into `CombatPhase`.
- The jME replay itself, in a module that depends on `galaxy-battle` and reads a `BattleReport`.
