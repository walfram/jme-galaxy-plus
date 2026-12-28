package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

/**
 * Sends some ships of a group to another planet: {@link SplitShipGroup} and {@link SendShipGroup} in one. The others
 * stay behind as the group they were. If all are to go, nothing is split.
 */
public final class SendPartOfGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final int ships;
	private final ShipGroupId newId;
	private final Planet origin;
	private final Planet destination;

	/**
	 * @param newId for the ships that leave the group, if some stay
	 */
	public SendPartOfGroup(Race race, ShipGroup shipGroup, int ships, ShipGroupId newId, Planet origin, Planet destination) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.ships = ships;
		this.newId = newId;
		this.origin = origin;
		this.destination = destination;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		SendShipGroup all = new SendShipGroup(race, shipGroup, origin, destination);
		if (ships == shipGroup.groupSize()) {
			all.applyTo(context);
			return;
		}
		// what holds for the group holds for a part of it, so nothing is split in vain
		all.check(context);
		new SplitShipGroup(race, shipGroup, ships, newId).applyTo(context);
		new SendShipGroup(race, context.shipGroups().findById(newId).orElseThrow(), origin, destination).applyTo(context);
	}
}
