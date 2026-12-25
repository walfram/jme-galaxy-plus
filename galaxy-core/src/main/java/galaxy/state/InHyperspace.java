package galaxy.state;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.ship.ShipGroup;

public record InHyperspace(ShipGroup group, Planet origin, Planet destination, Coordinates coordinates) implements ShipGroupState {

	public boolean arrivesThisTurn(GalaxyMap map, double speed) {
		return map.distance(coordinates, destination.coordinates()) - speed < GalaxyConstants.ARRIVAL_DISTANCE;
	}

	/**
	 * The group one turn of travel closer to its destination.
	 */
	public InHyperspace moved(GalaxyMap map, double speed) {
		return new InHyperspace(group, origin, destination, map.towards(coordinates, destination.coordinates(), speed));
	}

	@Override
	public InHyperspace sameFor(ShipGroup other) {
		return new InHyperspace(other, origin, destination, coordinates);
	}

	/**
	 * Groups that travel together can be a rounding error apart.
	 */
	@Override
	public boolean isSamePlaceAs(ShipGroupState other) {
		return other instanceof InHyperspace that
				&& origin.equals(that.origin)
				&& destination.equals(that.destination)
				&& coordinates.isNear(that.coordinates);
	}

	@Override
	public void serializeTo(ObjectNode target) {
		group.serializeTo(target);
		target.put("state", "HYPERSPACE");
		origin.planetId().serializeTo(target);
		target.put("destinationId", destination.planetId().value());
		coordinates.serializeTo(target.putObject("coordinates"));
	}
}
