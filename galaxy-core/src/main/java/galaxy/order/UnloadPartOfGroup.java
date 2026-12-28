package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Unloads everything from some ships of a group: {@link SplitShipGroup} and {@link UnloadShipGroup} in one. The others
 * keep their cargo and stay as the group they were. If all are to be unloaded, nothing is split.
 */
public final class UnloadPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 */
	public UnloadPartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		UnloadShipGroup all = new UnloadShipGroup(race, shipGroup);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// what holds for the group holds for a part of it, so nothing is split in vain
		all.check(context);
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new UnloadShipGroup(race, context.shipGroups().findById(newId).orElseThrow()).applyTo(context);
	}
}
