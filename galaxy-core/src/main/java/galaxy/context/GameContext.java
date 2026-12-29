package galaxy.context;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyMap;
import galaxy.Order;

import java.util.List;

/**
 * The whole state of a game. It hides nothing on purpose: it only keeps the map, the
 * turn number, how the game is won and the eight collections together and takes the players' orders, and each of them guards its
 * own rules. Take a single collection instead of the context where that is enough.
 *
 * @param battles  the battles of the current turn; not part of a saved game
 * @param bombings the bombings of the current turn; not part of a saved game
 * @param news     what else happened in the last turn; not part of a saved game
 */
public record GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions, Routes routes, TurnCounter turn, Victory victory, Battles battles, Bombings bombings, News news) {

	/**
	 * A game without cargo routes, in which nothing has happened this turn.
	 */
	public GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions, TurnCounter turn, Victory victory) {
		this(map, races, planets, shipGroups, productions, new Routes(), turn, victory, new Battles(), new Bombings(), new News());
	}

	/**
	 * A game at turn 0 that nobody can win. It ends only when no race is left.
	 */
	public GameContext(GalaxyMap map, Races races, Planets planets, ShipGroups shipGroups, Productions productions) {
		this(map, races, planets, shipGroups, productions, new TurnCounter(), new Victory());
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
	 * @throws IllegalStateException if the game is over, the race has left it, or the order can't be carried out now
	 */
	public void give(Order order) {
		if (victory.isOver()) {
			throw new IllegalStateException("The game is over");
		}
		if (races.hasQuit(order.race())) {
			throw new IllegalStateException("Race %s has left the game".formatted(order.race().raceId().value()));
		}
		order.race().noteOrder();
		order.applyTo(this);
	}

	/**
	 * Writes the game in the form {@link JsonGameContext} reads. Leaves out the battles, bombings and news,
	 * which are not needed to play on.
	 */
	public void serializeTo(ObjectNode target) {
		target.put("turn", turn.number());
		victory.serializeTo(target.putObject("victory"));
		map.serializeTo(target.putObject("map"));
		races.serializeTo(target.putObject("factions"));
		races.serializeQuitTo(target.putArray("quitRaces"));

		ObjectNode entities = target.putObject("entities");
		planets.serializeTo(entities.putArray("planets"));
		shipGroups.serializeTo(entities.putArray("shipGroups"));
		productions.serializeTo(entities.putArray("productions"));
		routes.serializeTo(entities.putArray("routes"));
	}
}
