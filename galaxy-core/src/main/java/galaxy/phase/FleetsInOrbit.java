package galaxy.phase;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.state.InOrbit;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The fleets at each planet where ships of at least two races are in orbit, so that a battle is
 * possible. The planet's owner is always included, even without ships there, as in OpenGS.
 * <p>
 * Groups keep the order of {@link ShipGroups}, because it decides how a battle goes.
 */
final class FleetsInOrbit {
	private final ShipGroups shipGroups;

	FleetsInOrbit(ShipGroups shipGroups) {
		this.shipGroups = shipGroups;
	}

	Map<Planet, Map<Race, Collection<ShipGroup>>> value() {
		Map<Planet, Map<Race, Collection<ShipGroup>>> fleets = new LinkedHashMap<>();
		for (InOrbit state : shipGroups.orbiting()) {
			fleets.computeIfAbsent(state.planet(), planet -> new LinkedHashMap<>())
					.computeIfAbsent(state.group().owner(), race -> new ArrayList<>())
					.add(state.group());
		}
		fleets.values().removeIf(races -> races.size() < 2);
		fleets.forEach((planet, races) -> planet.owner().ifPresent(owner -> races.putIfAbsent(owner, List.of())));
		return fleets;
	}
}
