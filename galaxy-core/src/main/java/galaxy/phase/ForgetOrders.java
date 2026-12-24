package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * The orders of this turn are done, so no race has given any for the next one yet.
 */
public final class ForgetOrders implements Phase {
	@Override
	public void execute(GameContext context) {
		context.races().forgetOrders();
	}
}
