package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.upgrade.UpgradeTarget;

/**
 * Upgrades all groups of a fleet by the rules of {@link UpgradeShipGroup}. If the planet hasn't enough effort,
 * every group gets the same part of its upgrade.
 */
public final class UpgradeFleet implements Order {
	private final Race race;
	private final String name;
	private final UpgradeTarget target;

	public UpgradeFleet(Race race, String name, UpgradeTarget target) {
		this.race = race;
		this.name = name;
		this.target = target;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		new Upgrade(race, context.shipGroups().fleet(race, name), target).applyTo(context);
	}
}
