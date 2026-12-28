package galaxy.players;

import galaxy.context.GameContext;

/**
 * Plays one race. It keeps no planets or ships from earlier turns, because the game may have been saved and loaded.
 */
public interface Player {
	void giveOrders(GameContext game);
}
