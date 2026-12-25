package galaxy.fullgame;

import galaxy.Race;
import galaxy.context.GameContext;

/**
 * One thing a {@link SimplePlayer} does every turn, such as settling free planets.
 */
interface Habit {
	void act(GameContext game, Race race);
}
