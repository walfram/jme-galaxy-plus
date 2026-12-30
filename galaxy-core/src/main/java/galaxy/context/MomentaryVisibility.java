package galaxy.context;

import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.state.ShipGroupState;

import java.util.List;
import java.util.Set;

/**
 * What somebody could see at one moment. It doesn't notice later changes of the game, but answers at once, however many
 * ships there are.
 *
 * @param identified the planets about which everything is known
 */
record MomentaryVisibility(Set<Planet> identified, List<ShipGroupState> ships, List<Approach> approaches, List<Coordinates> unidentified) implements Visibility {

	MomentaryVisibility {
		identified = Set.copyOf(identified);
		ships = List.copyOf(ships);
		approaches = List.copyOf(approaches);
		unidentified = List.copyOf(unidentified);
	}

	@Override
	public boolean identifies(Planet planet) {
		return identified.contains(planet);
	}
}
