package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import common.JsonChildren;
import common.JsonNumber;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;
import galaxy.state.*;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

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
	 * @throws IllegalArgumentException if two groups have the same ID, or one has no ships
	 * @throws IllegalStateException if the groups of a fleet aren't all at the same place
	 */
	public ShipGroups parse() {
		Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();
		Set<ShipGroupId> ids = new HashSet<>();
		Map<ShipGroup, String> fleets = new LinkedHashMap<>();
		new JsonChildren(source, "shipGroups").items().forEach(json -> {
			ShipGroup group = parseGroup(json);
			if (!ids.add(group.shipGroupId())) {
				throw new IllegalArgumentException("Duplicate ship group %s".formatted(group.shipGroupId().value()));
			}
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
				parseShips(json),
				new TechLevels(json.required("tech")),
				json.has("cargo") ? parseCargo(json.required("cargo")) : new EmptyCargo()
		);
	}

	private int parseShips(JsonNode json) {
		int ships = new JsonNumber(json, "size").whole();
		if (ships < 1) {
			throw new IllegalArgumentException("Ship group %s must have ships, but its size is %d".formatted(json.required("id").asText(), ships));
		}
		return ships;
	}

	private Cargo parseCargo(JsonNode json) {
		String type = json.required("type").asText();
		double quantity = new JsonNumber(json, "quantity").amount();
		return switch (type) {
			case "COLONISTS" -> new Colonists(quantity);
			case "MATERIALS" -> new Materials(quantity);
			case "CAPITAL" -> new Capital(quantity);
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
