package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;
import galaxy.context.ShipGroups;

/**
 * Moves every ship group in hyperspace by its speed.
 */
public final class MovePhase implements Phase {
	@Override
	public void execute(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		shipGroups.inHyperspace().forEach(state -> shipGroups.move(state.group(), context.map()));
	}
}
