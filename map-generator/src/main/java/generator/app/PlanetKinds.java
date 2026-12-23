package generator.app;

import galaxy.Planet;
import generator.GeneratedPlanets;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The {@link PlanetKind} of every planet on a map.
 */
final class PlanetKinds {
	private final GeneratedPlanets map;

	PlanetKinds(GeneratedPlanets map) {
		this.map = map;
	}

	Map<Planet, PlanetKind> byPlanet() {
		Map<Planet, PlanetKind> kinds = new HashMap<>();
		for (Planet planet : map.allPlanets()) {
			kinds.put(planet, bySize(planet.size().value()));
		}
		for (List<Planet> worlds : map.homeworlds()) {
			kinds.put(worlds.getFirst(), PlanetKind.HOMEWORLD);
			for (Planet daughter : worlds.subList(1, worlds.size())) {
				kinds.put(daughter, PlanetKind.DAUGHTER);
			}
		}
		return kinds;
	}

	private PlanetKind bySize(double size) {
		if (size >= 2000.0) return PlanetKind.SUPER_GIANT;
		if (size >= 1000.0) return PlanetKind.GIANT;
		if (size >= 500.0) return PlanetKind.NORMAL;
		if (size >= 10.0) return PlanetKind.SMALL;
		return PlanetKind.ASTEROID;
	}
}
