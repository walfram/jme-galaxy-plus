package galaxy.context;

import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.state.ShipGroupState;

import java.util.List;

/**
 * What somebody can see of a game. Where the planets are is known to everybody.
 */
public interface Visibility {

	/**
	 * Whether everything about the planet is known. If not, only its number and its place are.
	 */
	boolean identifies(Planet planet);

	/**
	 * The ship groups about which everything is known.
	 */
	List<ShipGroupState> ships();

	/**
	 * Unknown ships on their way to a planet of the one who looks.
	 */
	List<Approach> approaches();

	/**
	 * Where other unknown ships are between planets. Several groups at the same place can't be told apart.
	 */
	List<Coordinates> unidentified();

	/**
	 * The name of a planet, or its number if that is all that is known.
	 */
	default String nameOf(Planet planet) {
		return identifies(planet) ? planet.name() : "#" + planet.planetId().value();
	}
}
