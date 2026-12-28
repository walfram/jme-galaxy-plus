package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipType;

/**
 * Removes a ship type that has no ships and isn't being built, so its name can be used again.
 */
public final class RemoveShipType implements Order {
	private final Race race;
	private final ShipType shipType;

	public RemoveShipType(Race race, ShipType shipType) {
		this.race = race;
		this.shipType = shipType;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (context.shipGroups().contains(race, shipType)) {
			throw new IllegalStateException("Cannot remove ship type %s, race %s still has such ships".formatted(shipType.name(), race.raceId().value()));
		}

		if (context.productions().isBuilding(race, shipType)) {
			throw new IllegalStateException("Cannot remove ship type %s, race %s is still building it".formatted(shipType.name(), race.raceId().value()));
		}

		race.shipTypes().remove(shipType);
	}
}
