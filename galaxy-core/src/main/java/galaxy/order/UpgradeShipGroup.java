package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.upgrade.UpgradeTarget;

import java.util.List;

/**
 * Upgrades a ship group at a planet of its race, by the rules of OpenGS's {@code UpgradeShips}. The new
 * levels count at once and cost the planet effort, but the group can't fight or leave this turn. If the
 * planet hasn't enough effort, the group gets as much of the upgrade as there is effort for.
 */
public final class UpgradeShipGroup implements Order {
	private final Race race;
	private final ShipGroup shipGroup;
	private final UpgradeTarget target;

	public UpgradeShipGroup(Race race, ShipGroup shipGroup, UpgradeTarget target) {
		this.race = race;
		this.shipGroup = shipGroup;
		this.target = target;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		check(context);
		upgrade().applyTo(context);
	}

	/**
	 * Refuses the order if it can't be carried out. Changes nothing.
	 */
	void check(GameContext context) {
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}

		upgrade().check(context);
	}

	private Upgrade upgrade() {
		return new Upgrade(race, List.of(shipGroup), target);
	}
}
