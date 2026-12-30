package galaxy.plus.game.map;

import galaxy.plus.snapshot.PlanetSnapshot;

import java.util.Optional;

/**
 * Decides what clicks on the map and the Escape key mean.
 */
public interface MapClicks {

	/**
	 * @param planet that was clicked, empty beside all planets
	 * @param twice  whether this was the second click at the same place
	 */
	void click(Optional<PlanetSnapshot> planet, boolean twice);

	/**
	 * One step back.
	 */
	void back();
}
