package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.ship.ShipGroup;

public sealed interface ShipGroupState permits InOrbit, Launched, InTransfer, InHyperspace, InUpgrade {
	ShipGroup group();

	/**
	 * The same state and place for another group, such as one split off from this one.
	 */
	ShipGroupState sameFor(ShipGroup other);

	/**
	 * Whether the other group is in the same state, at the same place and on the same way.
	 */
	default boolean isSamePlaceAs(ShipGroupState other) {
		return sameFor(other.group()).equals(other);
	}

	/**
	 * Writes the ship group together with its state.
	 */
	void serializeTo(ObjectNode target);
}
