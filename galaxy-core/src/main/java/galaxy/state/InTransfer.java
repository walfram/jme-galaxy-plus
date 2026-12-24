package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.ship.ShipGroup;

/**
 * Launched, but given to another race this turn, so the new owner can't redirect it yet.
 */
public record InTransfer(ShipGroup group, Planet origin, Planet destination) implements ShipGroupState {

	@Override
	public InTransfer sameFor(ShipGroup other) {
		return new InTransfer(other, origin, destination);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		group.serializeTo(target);
		target.put("state", "TRANSFER");
		origin.planetId().serializeTo(target);
		target.put("destinationId", destination.planetId().value());
	}
}
