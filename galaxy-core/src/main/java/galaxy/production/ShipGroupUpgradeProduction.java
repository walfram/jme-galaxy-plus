package galaxy.production;

import galaxy.Production;
import galaxy.ProductionStage;
import galaxy.cargo.Materials;
import galaxy.ship.ShipGroup;

public final class ShipGroupUpgradeProduction implements Production {

	public ShipGroupUpgradeProduction(ShipGroup group) {}

	@Override
	public void produce() {

	}

	@Override
	public Materials cancel() {
		return new Materials();
	}

	@Override
	public ProductionStage stage() {
		return ProductionStage.GOODS;
	}
}
