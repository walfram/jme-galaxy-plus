package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;
import galaxy.state.*;

import java.util.LinkedHashMap;
import java.util.Map;

final class JsonShipGroups {

	private final JsonNode source;
	private final Races races;
	private final Planets planets;

	public JsonShipGroups(JsonNode source, Races races, Planets planets) {
		this.source = source;
		this.races = races;
		this.planets = planets;
	}

	/**
	 * @throws IllegalStateException if the groups of a fleet aren't all at the same place
	 */
	public ShipGroups parse() {
		Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();
		Map<ShipGroup, String> fleets = new LinkedHashMap<>();
		this.source.valueStream().forEach(json -> {
			ShipGroup group = parseGroup(json);
			ShipGroupState state = parseState(json, group);
			states.put(group, state);
			if (json.hasNonNull("fleetId")) {
				fleets.put(group, json.get("fleetId").asText());
			}
		});
		ShipGroups result = new ShipGroups(states);
		fleets.forEach(result::joinFleet);
		return result;
	}

	private ShipGroup parseGroup(JsonNode json) {
		Race owner = races.raceById(json.required("owner").asText());
		return new ShipGroup(
				new ShipGroupId(json),
				owner,
				owner.shipType(json.required("type").asText()),
				json.required("size").asInt(),
				new TechLevels(json.required("tech")),
				json.has("cargo") ? parseCargo(json.required("cargo")) : new EmptyCargo()
		);
	}

	private Cargo parseCargo(JsonNode json) {
		String type = json.required("type").asText();
		return switch (type) {
			case "COLONISTS" -> new Colonists(json.required("quantity").doubleValue());
			case "MATERIALS" -> new Materials(json.required("quantity").doubleValue());
			case "CAPITAL" -> new Capital(json.required("quantity").doubleValue());
			default -> throw new IllegalArgumentException("Unknown cargo type %s".formatted(type));
		};
	}

	private ShipGroupState parseState(JsonNode json, ShipGroup group) {
		String name = json.required("state").asText();
		return switch (name) {
			case "ORBIT" -> new InOrbit(group, planet(json, "planetId"));
			case "LAUNCHED" -> new Launched(group, planet(json, "planetId"), planet(json, "destinationId"));
			case "HYPERSPACE" ->
					new InHyperspace(group, planet(json, "planetId"), planet(json, "destinationId"), new Coordinates(json.required("coordinates")));
			case "UPGRADE" -> new InUpgrade(group, planet(json, "planetId"));
			case "TRANSFER" -> new InTransfer(group, planet(json, "planetId"), planet(json, "destinationId"));
			default -> throw new IllegalArgumentException("Unknown ship group state %s".formatted(name));
		};
	}

	private Planet planet(JsonNode json, String field) {
		return planets.findById(new PlanetId(json.required(field).asText()));
	}

}
