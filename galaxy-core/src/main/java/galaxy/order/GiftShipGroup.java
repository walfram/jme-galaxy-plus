package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

/**
 * Gives a ship group to another race, with its cargo and ship type. The group leaves its fleet, and keeps its
 * ID. If it was launched, but the new owner can't send ships that far, it stays in orbit.
 */
public final class GiftShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final Race recipient;

	public GiftShipGroup(Race race, ShipGroup shipGroup, Race recipient) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.recipient = recipient;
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

		if (!context.shipGroups().contains(shipGroup)) {
			throw new IllegalStateException("Ship group %s is no longer in the game".formatted(shipGroup.shipGroupId()));
		}

		Gift gift = new Gift(race, recipient);
		gift.requirePossible(context);
		gift.handOver(shipGroup, context);
	}
}
