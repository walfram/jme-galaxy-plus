package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;
import galaxy.context.ShipGroups;

/**
 * Launched ship groups leave orbit. They already travel in the {@link MovePhase} of the same turn.
 */
public final class SendShipGroupsPhase implements Phase {
	@Override
	public void execute(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		shipGroups.launched().forEach(state -> shipGroups.enterHyperspace(state.group()));
	}
}
