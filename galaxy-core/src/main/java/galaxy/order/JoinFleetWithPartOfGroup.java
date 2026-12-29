package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Puts some ships of a group into a fleet: {@link SplitShipGroup} and {@link JoinFleet} in one. The others stay as the
 * group they were, and in the fleet they were in. If all are to join, nothing is split.
 */
public final class JoinFleetWithPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;
	private final String name;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 */
	public JoinFleetWithPartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId, String name) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		JoinFleet all = new JoinFleet(race, shipGroup, name);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// what holds for the group holds for a part of it, so nothing is split in vain
		all.check(context);
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new JoinFleet(race, context.shipGroups().findById(newId).orElseThrow(), name).applyTo(context);
	}
}
