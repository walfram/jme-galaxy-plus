package galaxy;

public final class Effort {
	private final Planet planet;

	public Effort(Planet planet) {
		this.planet = planet;
	}

	public double value() {
		return GalaxyConstants.INDUSTRY_EFFORT * planet.industry().value() + GalaxyConstants.POPULATION_EFFORT * planet.population().value();
	}
}
