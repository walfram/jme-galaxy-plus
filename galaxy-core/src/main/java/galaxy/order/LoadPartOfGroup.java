package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Loads some ships of a group: {@link SplitShipGroup} and {@link LoadShipGroup} in one. The others stay as the group
 * they were. If all are to be loaded, nothing is split.
 */
public final class LoadPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;
	private final Cargo cargo;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 * @param cargo for all the ships to load together
	 */
	public LoadPartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId, Cargo cargo) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
		this.cargo = cargo;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		LoadShipGroup all = new LoadShipGroup(race, shipGroup, cargo);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// checked first, so that nothing is split in vain
		all.check(context, new ShipGroup(shipGroup, ships));
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new LoadShipGroup(race, context.shipGroups().findById(newId).orElseThrow(), cargo).applyTo(context);
	}
}
