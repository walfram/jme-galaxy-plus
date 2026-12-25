package galaxy.cargo;

import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Optional;

/**
 * What a ship group carries. The kinds are fixed by the game's rules, so a {@code switch} over them
 * needs no {@code default}: the compiler reports every one that misses a kind.
 */
public sealed interface Cargo permits Capital, Colonists, Materials, EmptyCargo {

	double quantity();

	/**
	 * Whether both are colonists, both are capital and so on, however much there is of each.
	 */
	default boolean isSameKindAs(Cargo other) {
		return getClass() == other.getClass();
	}

	/**
	 * Both cargoes in one hold, or empty if they are of different kinds, because a hold takes only
	 * one. No cargo at all combines with every kind.
	 */
	Optional<Cargo> combinedWith(Cargo other);

	/**
	 * Writes the {@code cargo} field of a ship group, or nothing if there is no cargo.
	 */
	void serializeTo(ObjectNode target);

	/**
	 * The materials left of this cargo when the ships carrying it are scrapped.
	 */
	Materials salvage();

	/**
	 * The given part of this cargo, such as 0.2 for a fifth of it.
	 */
	Cargo share(double fraction);
}
