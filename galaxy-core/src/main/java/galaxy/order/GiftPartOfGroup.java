package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Gives some ships of a group to another race: {@link SplitShipGroup} and {@link GiftShipGroup} in one. The others stay
 * as the group they were, and in its fleet. If all are given, nothing is split.
 */
public final class GiftPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;
	private final Race recipient;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 */
	public GiftPartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId, Race recipient) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
		this.recipient = recipient;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		GiftShipGroup all = new GiftShipGroup(race, shipGroup, recipient);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// what holds for the group holds for a part of it, so nothing is split in vain
		all.check(context);
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new GiftShipGroup(race, context.shipGroups().findById(newId).orElseThrow(), recipient).applyTo(context);
	}
}
