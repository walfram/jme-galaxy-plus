package galaxy.context;

import java.util.List;

/**
 * The whole state of a game. It hides nothing on purpose: it only keeps the four collections
 * together, and each of them guards its own rules. Take a single collection instead of the context
 * where that is enough.
 */
public record GameContext(Races races, Planets planets, ShipGroups shipGroups, Productions productions) {

	/**
	 * A game with nothing in it yet.
	 */
	public GameContext() {
		this(new Races(List.of()), new Planets(List.of()), new ShipGroups(), new Productions());
	}

}
