package galaxy.state;

import galaxy.GalaxyConstants;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.ship.ShipGroup;

public record InHyperspace(ShipGroup group, Planet origin, Planet destination, Coordinates coordinates) implements ShipGroupState {

	public boolean arrivesThisTurn(GalaxyMap map) {
		return map.distance(coordinates, destination.coordinates()) - group.speed() < GalaxyConstants.ARRIVAL_DISTANCE;
	}

	/**
	 * The group one turn of travel closer to its destination.
	 */
	public InHyperspace moved(GalaxyMap map) {
		return new InHyperspace(group, origin, destination, map.towards(coordinates, destination.coordinates(), group.speed()));
	}
}
