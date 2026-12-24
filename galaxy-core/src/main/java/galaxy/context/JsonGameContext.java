package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.GalaxyMap;

/**
 * Reads a saved game.
 */
public final class JsonGameContext {

	private final JsonNode root;

	public JsonGameContext(JsonNode root) {
		this.root = root;
	}

	public GameContext parse() {
		JsonNode entities = root.required("entities");
		Races races = new Races(root.required("factions"));
		Planets planets = new Planets(entities.required("planets"), races);
		ShipGroups shipGroups = new ShipGroups(
				new JsonShipGroups(entities.required("shipGroups"), races, planets).parse()
		);
		Productions productions = new Productions(
				new JsonProductions(entities.path("productions"), planets, shipGroups).parse()
		);
		return new GameContext(new GalaxyMap(root.required("map")), races, planets, shipGroups, productions);
	}

}
