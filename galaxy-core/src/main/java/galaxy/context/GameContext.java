package galaxy.context;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyMap;
import galaxy.Order;

import java.util.List;

/**
 * The whole state of a game. It hides nothing on purpose: it only keeps the map, the
 * turn number and the six collections together and takes the players' orders, and each of them guards its
 * own rules. Take a single collection instead of the context where that is enough.
 *
 * @param battles  the battles of the current turn; not part of a saved game
 * @param bombings the bombings of the current turn; not part of a saved game
 */
public record GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions, TurnCounter turn, Battles battles, Bombings bombings) {

	/**
	 * A game in which no battle has been fought and no planet bombed this turn.
	 */
	public GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions, TurnCounter turn) {
		this(map, races, planets, shipGroups, productions, turn, new Battles(), new Bombings());
	}

	/**
	 * A game at turn 0.
	 */
	public GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions) {
		this(map, races, planets, shipGroups, productions, new TurnCounter());
	}

	/**
	 * A game with nothing in it yet.
	 */
	public GameContext() {
		this(new GalaxyMap(1.0), new Races(List.of()), new Planets(List.of()), new ShipGroups(), new Productions());
	}

	/**
	 * Carries out a player's order. Even a refused one counts as given, because it shows the player is there.
	 *
	 * @throws IllegalStateException if the race has left the game, or the order can't be carried out now
	 */
	public void give(Order order) {
		if (races.hasQuit(order.race())) {
			throw new IllegalStateException("Race %s has left the game".formatted(order.race().raceId().value()));
		}
		order.race().noteOrder();
		order.applyTo(this);
	}

	/**
	 * Writes the game in the form {@link JsonGameContext} reads. Leaves out the battles and bombings,
	 * which are not needed to play on.
	 */
	public void serializeTo(ObjectNode target) {
		target.put("turn", turn.number());
		map.serializeTo(target.putObject("map"));
		races.serializeTo(target.putObject("factions"));
		races.serializeQuitTo(target.putArray("quitRaces"));

		ObjectNode entities = target.putObject("entities");
		planets.serializeTo(entities.putArray("planets"));
		shipGroups.serializeTo(entities.putArray("shipGroups"));
		productions.serializeTo(entities.putArray("productions"));
	}
}
