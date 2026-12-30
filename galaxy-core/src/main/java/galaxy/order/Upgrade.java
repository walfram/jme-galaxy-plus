package galaxy.order;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;
import galaxy.upgrade.JointUpgrade;
import galaxy.upgrade.ShipUpgrade;
import galaxy.upgrade.UpgradeTarget;

import java.util.Iterator;
import java.util.List;

/**
 * Upgrades ship groups at the same planet together, by the rules of {@link JointUpgrade}.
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
	 */
	void check(GameContext context) {
		Planet planet = requirePlanet(context);
		if (planet.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s is not owned by %s, cannot upgrade ship group".formatted(planet.name(), race.raceId().value()));
		}

		if (planet.effort().value() <= 0.0) {
			throw new IllegalStateException("Planet %s has no effort left this turn, cannot upgrade ship group".formatted(planet.name()));
		}

		for (ShipGroup group : groups) {
			if (!wantedFor(group).isUseful()) {
				throw new IllegalStateException("Ship group %s already has the requested tech levels".formatted(group.label()));
			}
		}
	}

	private Planet requirePlanet(GameContext context) {
		ShipGroup first = groups.getFirst();
		return context.shipGroups().stationedAt(first)
				.orElseThrow(() -> new IllegalStateException("Ship group %s is not in orbit or in upgrade".formatted(first.label())));
	}

	void applyTo(GameContext context) {
		check(context);
		Planet planet = requirePlanet(context);
		JointUpgrade upgrade = new JointUpgrade(groups.stream().map(this::wantedFor).toList(), planet.effort().value());

		planet.spend(upgrade.spent());
		Iterator<ShipUpgrade> affordable = upgrade.affordable().iterator();
		for (ShipGroup group : groups) {
			group.upgrade(affordable.next().levels());
			context.shipGroups().upgrade(group);
		}
	}

	private ShipUpgrade wantedFor(ShipGroup group) {
		return new ShipUpgrade(group.type(), group.groupSize(), group.techLevels(), target.levelsFor(group.type(), group.techLevels(), race.techLevels()));
	}
}
