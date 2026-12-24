package galaxy;

import galaxy.context.GameContext;

/**
 * What a player wants done. Give it with {@link GameContext#give}, so the game knows the player is there.
 */
public interface Order {

	/**
	 * The race whose player gives the order.
	 */
	Race race();

	void applyTo(GameContext context);

}
