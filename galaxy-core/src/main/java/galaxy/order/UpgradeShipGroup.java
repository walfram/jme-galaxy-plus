package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;
import galaxy.upgrade.UpgradeTarget;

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
		if (!shipGroup.owner().equals(race)) {
			throw new IllegalArgumentException("Ship group %s does not belong to race %s".formatted(shipGroup.shipGroupId(), race.raceId()));
		}

		Planet planet = context.shipGroups().stationedAt(shipGroup)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not in orbit or in upgrade".formatted(shipGroup.shipGroupId())));

		if (planet.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot upgrade ship group".formatted(planet.planetId(), race.raceId()));
		}

		double effort = planet.effort().value();
		if (effort <= 0.0) {
			throw new IllegalStateException("Planet %s has no effort left this turn, cannot upgrade ship group".formatted(planet.planetId()));
		}

		TechLevels wanted = target.levelsFor(shipGroup, race.techLevels());
		if (shipGroup.upgradeCost(wanted) <= 0.0) {
			throw new IllegalStateException("Ship group %s already has the requested tech levels".formatted(shipGroup.shipGroupId()));
		}

		TechLevels affordable = affordable(wanted, effort);
		planet.spend(shipGroup.upgradeCost(affordable));
		shipGroup.upgrade(affordable);
		context.shipGroups().upgrade(shipGroup);
	}

	private TechLevels affordable(TechLevels wanted, double effort) {
		double cost = shipGroup.upgradeCost(wanted);
		return effort < cost ? shipGroup.techLevels().partlyUpgradedTo(wanted, effort / cost) : wanted;
	}
}
