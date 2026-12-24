package galaxy.production;

import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.Planet;
import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.cargo.Capital;
import galaxy.cargo.Materials;

public final class CapitalProduction implements Production {

	private final Planet planet;

	public CapitalProduction(Planet planet) {
		this.planet = planet;
	}

	@Override
	public void produce() {
		planet.unloadCapital(new Capital(planet.manufacture(GalaxyConstants.CAPITAL_COST)));
	}

	@Override
	public boolean worksAt(Planet other) {
		return planet.equals(other);
	}

	@Override
	public Materials cancel() {
		return new Materials();
	}

	@Override
	public ProductionStage stage() {
		return ProductionStage.GOODS;
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.put("type", "CAPITAL");
	}
}
