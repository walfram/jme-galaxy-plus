package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.ship.ShipGroup;

public interface ShipGroupState {
	ShipGroup group();

	/**
	 * The same state and place for another group, such as one split off from this one.
	 */
	ShipGroupState sameFor(ShipGroup other);

	/**
	 * Writes the ship group together with its state.
	 */
	void serializeTo(ObjectNode target);
}
