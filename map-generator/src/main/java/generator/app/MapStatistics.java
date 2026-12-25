package generator.app;

import generator.GeneratedPlanets;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Counts a generated map's planets in total and per {@link PlanetKind}.
 */
public final class MapStatistics {
	private static final String ROW = "  %-22s %5d";

	private final long seed;
	private final GeneratedPlanets map;

	public MapStatistics(long seed, GeneratedPlanets map) {
		this.seed = seed;
		this.map = map;
	}

	public Map<PlanetKind, Integer> counts() {
		Map<PlanetKind, Integer> counts = new EnumMap<>(PlanetKind.class);
		for (PlanetKind kind : PlanetKind.values()) {
			counts.put(kind, 0);
		}
		new PlanetKinds(map).byPlanet().values().forEach(kind -> counts.merge(kind, 1, Integer::sum));
		return counts;
	}

	public List<String> lines() {
		List<String> lines = new ArrayList<>();
		lines.add("Seed: " + seed);
		lines.add("Races: " + map.homeworlds().size());
		lines.add("Planets: " + map.allPlanets().size());
		lines.add("Map size: %1$.0f x %1$.0f".formatted(map.map().size()));
		counts().forEach((kind, count) -> lines.add(ROW.formatted(kind.label(), count)));
		return lines;
	}
}
