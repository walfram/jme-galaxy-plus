package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;

/**
 * Joins equal ship groups of races that gave no orders this turn, as in OpenGS. Players who did may have
 * split a group on purpose, so theirs stay as they are.
 */
public final class JoinShipGroups implements Phase {
	@Override
	public void execute(GameContext context) {
		context.races().withoutOrders().forEach(context.shipGroups()::joinEqual);
	}
}
