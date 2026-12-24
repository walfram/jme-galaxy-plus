package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.ship.ShipGroup;

public record InUpgrade(ShipGroup group, Planet planet) implements ShipGroupState {

	@Override
	public void serializeTo(ObjectNode target) {
		group.serializeTo(target);
		target.put("state", "UPGRADE");
		planet.planetId().serializeTo(target);
	}
}
