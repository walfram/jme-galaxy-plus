package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Forgets the battles and bombings of the previous turn, so the game holds only those of the current one.
 */
public final class ClearReports implements Phase {
	@Override
	public void execute(GameContext context) {
		context.battles().clear();
		context.bombings().clear();
	}
}
