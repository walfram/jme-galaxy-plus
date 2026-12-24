package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.ship.ShipGroup;

public record InOrbit(ShipGroup group, Planet planet) implements ShipGroupState {

	@Override
	public InOrbit sameFor(ShipGroup other) {
		return new InOrbit(other, planet);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		group.serializeTo(target);
		target.put("state", "ORBIT");
		planet.planetId().serializeTo(target);
	}
}
