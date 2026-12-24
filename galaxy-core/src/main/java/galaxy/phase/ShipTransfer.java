package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;
import galaxy.context.ShipGroups;

/**
 * Launched ship groups that were given away can be sent on by their new owner.
 */
public final class ShipTransfer implements Phase {
	@Override
	public void execute(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		shipGroups.transferring().forEach(state -> shipGroups.completeTransfer(state.group()));
	}
}
