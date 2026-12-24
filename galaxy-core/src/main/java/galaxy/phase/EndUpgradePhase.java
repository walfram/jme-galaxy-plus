package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;
import galaxy.context.ShipGroups;

/**
 * Upgraded ship groups return to orbit. Combat and bombing are over by then, so an upgrade costs a group
 * its part in both.
 */
public final class EndUpgradePhase implements Phase {
	@Override
	public void execute(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		shipGroups.upgrading().forEach(state -> shipGroups.completeUpgrade(state.group()));
	}
}
