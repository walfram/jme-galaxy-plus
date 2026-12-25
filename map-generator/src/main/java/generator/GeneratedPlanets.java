package generator;

import galaxy.GalaxyMap;
import galaxy.Planet;

import java.util.List;

public interface GeneratedPlanets {
	/**
	 * The map the planets lie on, with (0, 0) in the middle.
	 */
	GalaxyMap map();

	List<Planet> allPlanets();

	List<List<Planet>> homeworlds();
}
