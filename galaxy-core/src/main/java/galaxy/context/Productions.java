package galaxy.context;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.Science;
import galaxy.cargo.Materials;
import galaxy.production.ResearchScienceProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipType;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

public final class Productions {

	private final Map<Planet, Production> productions = new LinkedHashMap<>();

	public Productions(Map<Planet, Production> source) {
		this.productions.putAll(source);
	}

	public Productions() {
		this(Map.of());
	}

	public Optional<Production> atPlanet(Planet planet) {
		return Optional.ofNullable(productions.get(planet));
	}

	/**
	 * Replaces the planet's production. Materials of the previous one go back to the planet, so the
	 * production can be changed any number of times before the turn runs.
	 *
	 * @throws IllegalArgumentException if the production was made for another planet, or needs a ship type or
	 *         science the race hasn't defined
	 */
	public void start(Planet planet, Race race, Production production) {
		if (!production.worksAt(planet)) {
			throw new IllegalArgumentException("Production was made for another planet, cannot start it at planet %s".formatted(planet.planetId()));
		}

		if (!production.availableTo(race)) {
			throw new IllegalArgumentException("Race %s hasn't defined what planet %s is to produce".formatted(race.raceId(), planet.planetId()));
		}

		if (productions.containsKey(planet)) {
			Production prev = productions.get(planet);
			Materials prevMaterials = prev.cancel();
			planet.unloadMaterials(prevMaterials);
		}
		productions.put(planet, production);
	}

	/**
	 * Ends the planet's production, if it has one, because nobody is left there. Unlike in
	 * {@link #start}, materials of unfinished work are lost.
	 */
	public void abandon(Planet planet) {
		productions.remove(planet);
	}

	public boolean isBuilding(Race race, ShipType shipType) {
		return ownedBy(race).anyMatch(production ->
				production instanceof ShipGroupBuildProduction build && build.builds(shipType));
	}

	public boolean isResearching(Race race, Science science) {
		return ownedBy(race).anyMatch(production ->
				production instanceof ResearchScienceProduction research && research.researches(science));
	}

	private Stream<Production> ownedBy(Race race) {
		return productions.entrySet().stream()
				.filter(entry -> entry.getKey().owner().filter(race::equals).isPresent())
				.map(Map.Entry::getValue);
	}

	/**
	 * Runs one turn of production on all owned planets, stage by stage.
	 */
	public void produce() {
		productions.entrySet().stream()
				.filter(entry -> entry.getKey().owner().isPresent())
				.map(Map.Entry::getValue)
				.sorted(Comparator.comparing(Production::stage))
				.forEach(Production::produce);
	}

	public void serializeTo(ArrayNode target) {
		productions.forEach((planet, production) -> {
			ObjectNode json = target.addObject();
			planet.planetId().serializeTo(json);
			production.serializeTo(json);
		});
	}
}
