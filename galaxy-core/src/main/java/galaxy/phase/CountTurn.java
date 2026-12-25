package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Starts the next turn, so everything that happens in the other phases belongs to it.
 */
public final class CountTurn implements Phase {
	@Override
	public void execute(GameContext context) {
		context.turn().startNext();
	}
}
