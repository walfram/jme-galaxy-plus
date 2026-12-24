package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;

/**
 * Runs the productions of all planets with the effort they have left, then grows their population, as in
 * OpenGS. Afterwards every planet has its full effort again.
 */
public final class ProductionPhase implements Phase {

	private final Phase populationGrowth = new PopulationGrowth();

	@Override
	public void execute(GameContext context) {
		context.productions().produce();
		populationGrowth.execute(context);
		context.planets().restoreEffort();
	}
}
