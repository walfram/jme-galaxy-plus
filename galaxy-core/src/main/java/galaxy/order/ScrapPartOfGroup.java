package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Takes some ships of a group apart: {@link SplitShipGroup} and {@link ScrapShipGroup} in one. The others stay as the
 * group they were. If all are to be scrapped, nothing is split.
 */
public final class ScrapPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;

	public ScrapPartOfGroup(Race race, ShipGroup shipGroup, int ships) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		ScrapShipGroup all = new ScrapShipGroup(race, shipGroup);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// what holds for the group holds for a part of it, so nothing is split in vain
		all.check(context);
		ShipGroupId part = new ShipGroupId();
		new SplitShipGroup(race, shipGroup, ships, part).applyTo(context);
		new ScrapShipGroup(race, context.shipGroups().findById(part).orElseThrow()).applyTo(context);
	}
}
