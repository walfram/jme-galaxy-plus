package galaxy;

/**
 * What a planet can still do this turn: all it is capable of, less what was already spent.
 */
public final class Effort {
	private final Planet planet;
	private final double spent;

	public Effort(Planet planet, double spent) {
		this.planet = planet;
		this.spent = spent;
	}

	public Effort(Planet planet) {
		this(planet, 0.0);
	}

	public double value() {
		double full = GalaxyConstants.INDUSTRY_EFFORT * planet.industry().value() + GalaxyConstants.POPULATION_EFFORT * planet.population().value();
		return Math.max(full - spent, 0.0);
	}
}
