package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import common.JsonChildren;
import galaxy.Planet;
import galaxy.Production;
import galaxy.planet.PlanetId;
import galaxy.production.CapitalProduction;
import galaxy.production.MaterialsProduction;
import galaxy.production.ResearchScienceProduction;
import galaxy.production.ResearchTechProduction;
import galaxy.production.ShipGroupBuildProduction;

import java.util.LinkedHashMap;
import java.util.Map;

final class JsonProductions {

	private final JsonNode source;
	private final Planets planets;
	private final ShipGroups shipGroups;

	/**
	 * @param shipGroups where ship building puts finished ships
	 */
	public JsonProductions(JsonNode source, Planets planets, ShipGroups shipGroups) {
		this.source = source;
		this.planets = planets;
		this.shipGroups = shipGroups;
	}

	public Map<Planet, Production> parse() {
		Map<Planet, Production> result = new LinkedHashMap<>();
		new JsonChildren(source, "productions").items().forEach(json -> {
			Planet planet = planets.findById(new PlanetId(json));
			if (result.put(planet, parseProduction(json, planet)) != null) {
				throw new IllegalArgumentException("Planet %s has more than one production".formatted(planet.planetId().value()));
			}
		});
		return result;
	}

	private Production parseProduction(JsonNode json, Planet planet) {
		String type = json.required("type").asText();
		return switch (type) {
			case "CAPITAL" -> new CapitalProduction(planet);
			case "MATERIALS" -> new MaterialsProduction(planet);
			case "SHIPS" -> new ShipGroupBuildProduction(json, planets, shipGroups);
			case "TECH" -> new ResearchTechProduction(json, planets);
			case "SCIENCE" -> new ResearchScienceProduction(
					planet,
					planet.owner().orElseThrow().sciences().findByName(json.required("target").asText()));
			default -> throw new IllegalArgumentException("Unknown production type %s".formatted(type));
		};
	}

}
