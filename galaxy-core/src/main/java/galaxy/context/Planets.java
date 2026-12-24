package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.Planet;
import galaxy.planet.PlanetId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Planets {
	private final Map<PlanetId, Planet> planets;

	public Planets(Map<PlanetId, Planet> planets) {
		this.planets = planets;
	}

	public Planets(JsonNode src, Races races) {
		this(
				src.valueStream()
						.map(json -> new Planet(json, races))
						.toList()
		);
	}

	public Planets(List<Planet> planets) {
		this(planets.stream()
				.collect(
						Collectors.toUnmodifiableMap(
								Planet::planetId,
								planet -> planet
						)
				)
		);
	}

	public int size() {
		return planets.size();
	}

	/**
	 * One turn of population growth on all owned planets.
	 */
	public void growPopulation() {
		planets.values().stream()
				.filter(planet -> planet.owner().isPresent())
				.forEach(Planet::growPopulation);
	}

	public Planet findById(PlanetId planetId) {
		return Optional.ofNullable(planets.get(planetId))
				.orElseThrow(() -> new IllegalArgumentException("Unknown planet %s".formatted(planetId.value())));
	}
}
