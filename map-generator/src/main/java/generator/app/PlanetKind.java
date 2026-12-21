package generator.app;

import galaxy.Planet;
import generator.GeneratedPlanets;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a planet is on the map: a race's homeworld or daughter world, or a free planet
 * classed by size like {@link generator.classic.ClassicPlanetDistribution}.
 * Listed from most to least important.
 */
public enum PlanetKind {
	HOMEWORLD("homeworld", 'A'),
	DAUGHTER("daughter world", 'a'),
	SUPER_GIANT("super giant (2000+)", '@'),
	GIANT("giant (1000+)", '&'),
	NORMAL("normal (500+)", '+'),
	SMALL("small (10+)", '*'),
	ASTEROID("asteroid", '.');

	private final String label;
	private final char symbol;

	PlanetKind(String label, char symbol) {
		this.label = label;
		this.symbol = symbol;
	}

	public String label() {
		return label;
	}

	/**
	 * Map symbol of free planets; homeworlds and daughter worlds use their race letter instead.
	 */
	public char symbol() {
		return symbol;
	}

	public static PlanetKind bySize(double size) {
		if (size >= 2000.0) return SUPER_GIANT;
		if (size >= 1000.0) return GIANT;
		if (size >= 500.0) return NORMAL;
		if (size >= 10.0) return SMALL;
		return ASTEROID;
	}

	public static Map<Planet, PlanetKind> of(GeneratedPlanets map) {
		Map<Planet, PlanetKind> kinds = new HashMap<>();
		for (Planet planet : map.allPlanets()) {
			kinds.put(planet, bySize(planet.size().value()));
		}
		for (List<Planet> worlds : map.homeworlds()) {
			kinds.put(worlds.getFirst(), HOMEWORLD);
			for (Planet daughter : worlds.subList(1, worlds.size())) {
				kinds.put(daughter, DAUGHTER);
			}
		}
		return kinds;
	}
}
