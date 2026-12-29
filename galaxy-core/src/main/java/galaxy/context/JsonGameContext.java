package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import common.JsonNumber;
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
		Races races = new Races(root.required("factions"), root.path("quitRaces"));
		Planets planets = new Planets(entities.required("planets"), races);
		ShipGroups shipGroups = new JsonShipGroups(entities.required("shipGroups"), races, planets).parse();
		Productions productions = new Productions(
				new JsonProductions(entities.path("productions"), planets, shipGroups).parse()
		);
		return new GameContext(new GalaxyMap(root.required("map")), races, planets, shipGroups, productions,
				new Routes(entities.path("routes"), planets), turn(), victory(), new Battles(), new Bombings(), new News());
	}

	/**
	 * Games saved before they could be won go on without a winner.
	 */
	private Victory victory() {
		JsonNode victory = root.path("victory");
		return victory.isMissingNode() ? new Victory() : new Victory(victory);
	}

	/**
	 * Games saved before turns were counted have no number, and go on from turn 0.
	 */
	private TurnCounter turn() {
		return new TurnCounter(new JsonNumber(root, "turn").wholeOr(0));
	}

}
