package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import common.JsonChildren;
import galaxy.Planet;
import galaxy.Race;
import galaxy.planet.PlanetId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Planets {
	private final Map<PlanetId, Planet> planets;

	public Planets(Map<PlanetId, Planet> planets) {
		this.planets = new LinkedHashMap<>(planets);
	}

	public Planets(JsonNode src, Races races) {
		this(
				new JsonChildren(src, "planets").items()
						.map(json -> new Planet(json, races))
						.toList()
		);
	}

	public Planets(List<Planet> planets) {
		this((Map<PlanetId, Planet>) planets.stream()
				.collect(
						Collectors.toMap(
								Planet::planetId,
								planet -> planet,
								(planet, other) -> {
									throw new IllegalArgumentException("Duplicate planet %s".formatted(planet.planetId().value()));
								},
								LinkedHashMap::new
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

	/**
	 * All planets have their full effort for the next turn, even those nobody lives on now.
	 */
	public void restoreEffort() {
		planets.values().forEach(Planet::restoreEffort);
	}

	/**
	 * Every planet of the map, whoever owns it.
	 */
	public List<Planet> all() {
		return List.copyOf(planets.values());
	}

	public List<Planet> ownedBy(Race race) {
		return planets.values().stream()
				.filter(planet -> planet.owner().filter(race::equals).isPresent())
				.toList();
	}

	public Planet findById(PlanetId planetId) {
		return Optional.ofNullable(planets.get(planetId))
				.orElseThrow(() -> new IllegalArgumentException("Unknown planet %s".formatted(planetId.value())));
	}

	/**
	 * Names a planet. Spaces around the name don't count.
	 *
	 * @throws IllegalArgumentException if the name is blank
	 * @throws IllegalStateException if a planet already has this name, or another planet has it as its number
	 */
	public void rename(Planet planet, String newName) {
		String name = newName.strip();
		if (name.isEmpty()) {
			throw new IllegalArgumentException("Planet %s needs a name".formatted(planet.planetId().value()));
		}

		PlanetId sameNumber = new PlanetId(name);
		boolean isNumberOfAnother = planets.containsKey(sameNumber) && !planet.planetId().equals(sameNumber);
		if (isNumberOfAnother || planets.values().stream().anyMatch(other -> other.isNamed(name))) {
			throw new IllegalStateException("Planet name %s is already in use".formatted(name));
		}

		planet.rename(name);
	}

	public void serializeTo(ArrayNode target) {
		planets.values().forEach(planet -> planet.serializeTo(target.addObject()));
	}
}
