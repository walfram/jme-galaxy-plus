package galaxy.context;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyMap;

import java.util.List;

/**
 * The whole state of a game. It hides nothing on purpose: it only keeps the map and the four
 * collections together, and each of them guards its own rules. Take a single collection instead of the context
 * where that is enough.
 */
public record GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions) {

	/**
	 * A game with nothing in it yet.
	 */
	public GameContext() {
		this(new GalaxyMap(1.0), new Races(List.of()), new Planets(List.of()), new ShipGroups(), new Productions());
	}

	/**
	 * Writes the whole game in the form {@link JsonGameContext} reads.
	 */
	public void serializeTo(ObjectNode target) {
		map.serializeTo(target.putObject("map"));
		races.serializeTo(target.putObject("factions"));

		ObjectNode entities = target.putObject("entities");
		planets.serializeTo(entities.putArray("planets"));
		shipGroups.serializeTo(entities.putArray("shipGroups"));
		productions.serializeTo(entities.putArray("productions"));
	}
}
