package galaxy.context;

import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.cargo.Materials;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class Productions {

	private final Map<Planet, Production> productions = new HashMap<>();

	public Productions(Map<Planet, Production> source) {
		this.productions.putAll(source);
	}

	public Productions() {
		this(Map.of());
	}

	public Optional<Production> atPlanet(Planet planet) {
		return Optional.ofNullable(productions.get(planet));
	}

	public void start(Planet planet, Race race, Production production) {
		if (productions.containsKey(planet)) {
			Production prev = productions.get(planet);
			Materials prevMaterials = prev.cancel();
			planet.unloadMaterials(prevMaterials);
		}
		productions.put(planet, production);
	}
}
