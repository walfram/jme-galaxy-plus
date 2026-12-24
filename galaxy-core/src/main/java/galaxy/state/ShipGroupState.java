package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.ship.ShipGroup;

public interface ShipGroupState {
	ShipGroup group();

	/**
	 * Writes the ship group together with its state.
	 */
	void serializeTo(ObjectNode target);
}
