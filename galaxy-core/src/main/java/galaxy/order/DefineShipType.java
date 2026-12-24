package galaxy.order;

import galaxy.context.GameContext;
import galaxy.Order;
import galaxy.Race;
import galaxy.ship.ShipType;

public final class DefineShipType implements Order {
	private final Race race;
	private final ShipType shipType;

	public DefineShipType(Race race, ShipType shipType) {
		this.race = race;
		this.shipType = shipType;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		race.shipTypes().add(shipType);
	}
}
