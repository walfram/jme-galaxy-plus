package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Ends the game when somebody has won it, or nobody is left. Port of OpenGS's {@code CheckVictoryPhase}.
 */
public final class VictoryCheck implements Phase {
	@Override
	public void execute(GameContext context) {
		context.victory().check(context.races(), context.planets());
	}
}
