package galaxy.order;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;
import galaxy.upgrade.UpgradeTarget;

import java.util.List;

/**
 * Upgrades ship groups at the same planet together. If the planet hasn't enough effort for all, every group
 * gets the same part of its upgrade.
 */
final class Upgrade {
	private final Race race;
	private final List<ShipGroup> groups;
	private final UpgradeTarget target;

	Upgrade(Race race, List<ShipGroup> groups, UpgradeTarget target) {
		this.race = race;
		this.groups = groups;
		this.target = target;
	}

	/**
	 * Refuses the upgrade if it can't be carried out. Changes nothing.
	 *
	 * @return the effort for all of it
	 */
	double check(GameContext context) {
		Planet planet = requirePlanet(context);
		if (planet.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot upgrade ship group".formatted(planet.planetId(), race.raceId()));
		}

		if (planet.effort().value() <= 0.0) {
			throw new IllegalStateException("Planet %s has no effort left this turn, cannot upgrade ship group".formatted(planet.planetId()));
		}

		double cost = 0.0;
		for (ShipGroup group : groups) {
			double groupCost = group.upgradeCost(wantedFor(group));
			if (groupCost <= 0.0) {
				throw new IllegalStateException("Ship group %s already has the requested tech levels".formatted(group.shipGroupId()));
			}
			cost += groupCost;
		}
		return cost;
	}

	private Planet requirePlanet(GameContext context) {
		ShipGroup first = groups.getFirst();
		return context.shipGroups().stationedAt(first)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not in orbit or in upgrade".formatted(first.shipGroupId())));
	}

	void applyTo(GameContext context) {
		double cost = check(context);
		Planet planet = requirePlanet(context);
		double effort = planet.effort().value();

		for (ShipGroup group : groups) {
			TechLevels wanted = wantedFor(group);
			TechLevels affordable = effort < cost ? group.techLevels().partlyUpgradedTo(wanted, effort / cost) : wanted;
			planet.spend(group.upgradeCost(affordable));
			group.upgrade(affordable);
			context.shipGroups().upgrade(group);
		}
	}

	private TechLevels wantedFor(ShipGroup group) {
		return target.levelsFor(group, race.techLevels());
	}
}
