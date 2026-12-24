package galaxy.phase;

import galaxy.Phase;
import galaxy.context.GameContext;

/**
 * Grows the population of all owned planets. A hidden last step of {@link ProductionPhase}: players
 * can't order it, and it always runs.
 */
final class PopulationGrowth implements Phase {
	@Override
	public void execute(GameContext context) {
		context.planets().growPopulation();
	}
}
