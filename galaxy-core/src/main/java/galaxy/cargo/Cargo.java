package galaxy.cargo;

/**
 * What a ship group carries. The kinds are fixed by the game's rules, so a {@code switch} over them
 * needs no {@code default}: the compiler reports every one that misses a kind.
 */
public sealed interface Cargo permits Capital, Colonists, Materials, EmptyCargo {

	double quantity();

	Cargo add(Cargo other);
}
