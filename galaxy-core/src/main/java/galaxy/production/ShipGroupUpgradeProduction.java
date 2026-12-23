package galaxy.production;

import galaxy.Production;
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
}
