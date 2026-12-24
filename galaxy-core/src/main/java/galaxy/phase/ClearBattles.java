package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Forgets the battles of the previous turn, so the game holds only those of the current one.
 */
public final class ClearBattles implements Phase {
	@Override
	public void execute(GameContext context) {
		context.battles().clear();
	}
}
