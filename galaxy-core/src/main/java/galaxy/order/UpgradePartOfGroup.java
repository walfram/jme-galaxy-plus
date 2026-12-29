package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;

/**
 * Upgrades some ships of a group: {@link SplitShipGroup} and {@link UpgradeShipGroup} in one. The others stay as the
 * group they were. If all are to be upgraded, nothing is split.
 */
public final class UpgradePartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;
	private final UpgradeTarget target;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 */
	public UpgradePartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId, UpgradeTarget target) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
		this.target = target;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		UpgradeShipGroup all = new UpgradeShipGroup(race, shipGroup, target);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// checked first, so that nothing is split in vain; whether it is refused doesn't depend on the number of ships
		all.check(context);
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new UpgradeShipGroup(race, context.shipGroups().findById(newId).orElseThrow(), target).applyTo(context);
	}
}
