package galaxy.production;

import galaxy.Planet;
import galaxy.Production;
import galaxy.context.GameContext;
import galaxy.cargo.Capital;
import galaxy.cargo.Materials;

public final class CapitalProduction implements Production {

	private static final double COST = 5.0;

	private final Planet planet;

	public CapitalProduction(Planet planet) {
		this.planet = planet;
	}

	@Override
	public void produce(GameContext context) {
		planet.unloadCapital(new Capital(planet.manufacture(COST)));
	}

	@Override
	public Materials cancel() {
		return new Materials();
	}
}
