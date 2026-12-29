package galaxy.context;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Travel;
import galaxy.planet.Coordinates;
import galaxy.state.InHyperspace;

/**
 * What a race learns about foreign ships that come to one of its planets. Whose they are and what they can do stays
 * unknown.
 *
 * @param place where they are now
 * @param speed that of their fleet, if they are in one
 * @param mass  of all ships of the group together
 */
public record Approach(Planet origin, Planet destination, Coordinates place, double speed, double mass) {

	Approach(InHyperspace state, ShipGroups groups) {
		this(state.origin(), state.destination(), state.coordinates(), groups.travelSpeed(state.group()), state.group().mass() * state.group().groupSize());
	}

	/**
	 * The turns until they are there.
	 */
	public int turns(GalaxyMap map) {
		return new Travel(map, speed).turns(place, destination.coordinates());
	}
}
