# Code design

How objects are designed in the active modules: `galaxy-core`, `galaxy-battle`, `map-generator`, `hex-grid` and `shared`. It is about design, not formatting.

Each section gives the rules, and often an example from the code. Places that don't follow them yet are listed in [problems.md](problems.md), under "Better organization"; open design questions are there under "Decisions to make".

## Objects, not data holders

- **No getters or setters.** No `getX()` or `setX()`. A method is named after what it returns (`mass()`, `owner()`) or what it does (`launch()`, `declarePeaceTo()`).
- **Tell, don't ask.** Ask an object to do the work instead of taking its data out, calculating, and putting the result back. Renaming `getMaterials()` to `materials()` is not enough by itself.
- **Don't hand out mutable internals.** Return an immutable value or a copy. Changes go through a method of the owner.
- **Don't reach through objects.** Avoid chains such as `a.b().c().change()`.
- **Plain data is fine at the edges,** such as reports and JSON. Use records there.

Good: there are no getters or setters. `ShipGroups.launch()` checks and performs a transition itself, and `ShipGroup` calculates its own speed, attack and defence. Productions call `Planet.manufacture()` instead of doing the calculation with the planet's data.

## Immutability

- Prefer immutable objects. Use a `record` for a value.
- Let only things that change during the game have state, such as `Planet`, `Race` and `ShipGroups`.
- Don't give one method name two meanings, one that changes the object and one that returns a new one.
- Constructors leave the object ready to use, with no `init...()` calls needed afterwards.

Good: coordinates, sizes, ship types, tech levels, cargo and ship group states are records.

## No null

- Don't return `null` or pass it as an argument.
- Use `Optional` when something may be missing, an "empty" object when it has sensible behaviour (`EmptyCargo`), and an exception when it must exist.

Good: `Planet.owner()` is an `Optional`, a ship group without cargo holds `EmptyCargo`, and looking up an unknown race, planet or ship type throws an exception that names it.

## SOLID

### Single responsibility

A class has one reason to change, and its name says what it is.

- Good: each order, phase and production is its own small class. `BattleGenerator` only connects the steps of a battle: `BattleRaces`, `InvolvedRaces`, `BattleRounds` and `BattleOutcome`.

### Open/closed

Add behaviour by adding a class, not by editing a `switch` on types.

- Good: a new `FleetKind` or `Phase` is a new class added to one list.
- Exception: a `switch` over a small set of kinds fixed by the rules is fine when the interface is `sealed` and there is no `default`, as with `Cargo`. The compiler then finds every missing case.

### Liskov substitution

Every implementation keeps the promise of its interface, with no `null` and no surprise exceptions.

### Interface segregation

Keep interfaces small, one to three methods where possible.

- Good: `Order`, `Phase`, `Industry`, `Population` and `Weighted` have one method each.

### Dependency inversion

Rules depend on interfaces. Pass collaborators in through the constructor.

- Good: `StandardTurn` can be given its phases, and the rules don't depend on the UI.

## Composition and static methods

- Prefer `final` classes and composition. Inheritance is allowed where it fits better, for example when jMonkeyEngine expects a subclass or when subclasses really are special cases of one thing. Leave out `final` only on classes meant to be extended.
- Wrap an object to add a rule, as `CappedPopulation` does with a planet's size.
- Avoid static methods, private ones too; make an object or an instance method instead. Named factories such as `MapConfig.load()` are fine.

Good: outside `shared`, no class extends another.

## Constructors

- One main constructor sets the fields. The others call it with `this(...)`.
- Constructors only assign and convert; the real work happens in a method.

## Exceptions to the rules

Battles must use random numbers in the same order as OpenGS, so results can be compared. This explains some details in `Hunter`, `BattleShips` and `ArmedFirst` that look unnecessary. `BattleRegressionTest` fails if the order changes.
