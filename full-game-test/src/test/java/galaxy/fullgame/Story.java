package galaxy.fullgame;

import galaxy.context.GameContext;

/**
 * Tells what happens in a game.
 */
interface Story {
	void begin(GameContext game);

	/**
	 * Starts telling about a turn, before any orders are given.
	 */
	TurnStory turn(GameContext game);

	void end(GameContext game);
}
