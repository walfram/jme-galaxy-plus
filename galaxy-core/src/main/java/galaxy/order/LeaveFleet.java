package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

/**
 * Takes a ship group out of its fleet. It goes on the same way, but at its own speed.
 */
public final class LeaveFleet implements Order {
	private final Race race;
	private final ShipGroup shipGroup;

	public LeaveFleet(Race race, ShipGroup shipGroup) {
		this.race = race;
		this.shipGroup = shipGroup;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}
		if (context.shipGroups().fleetOf(shipGroup).isEmpty()) {
			throw new IllegalStateException("Ship group %s is in no fleet".formatted(shipGroup.shipGroupId()));
		}

		context.shipGroups().leaveFleet(shipGroup);
	}
}
