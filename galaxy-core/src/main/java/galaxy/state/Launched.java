package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.ship.ShipGroup;

public record Launched(ShipGroup group, Planet origin, Planet destination) implements ShipGroupState {

	@Override
	public Launched sameFor(ShipGroup other) {
		return new Launched(other, origin, destination);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		group.serializeTo(target);
		target.put("state", "LAUNCHED");
		origin.planetId().serializeTo(target);
		target.put("destinationId", destination.planetId().value());
	}
}
