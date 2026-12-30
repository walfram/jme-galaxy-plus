package galaxy.plus.snapshot.ships;

import galaxy.Tech;
import galaxy.plus.snapshot.Amount;
import galaxy.ship.TechLevels;
import galaxy.upgrade.JointUpgrade;
import galaxy.upgrade.ShipUpgrade;

import java.util.List;
import java.util.stream.DoubleStream;
import java.util.stream.Stream;

/**
 * What the player reads about one upgrade of some ships.
 *
 * @param upgrade its effort is 0 if the ships can't be upgraded here
 */
record UpgradePlan(JointUpgrade upgrade) {

	/**
	 * Whether it improves any of the ships.
	 */
	boolean isUseful() {
		return upgrade.wanted().stream().anyMatch(ShipUpgrade::isUseful);
	}

	/**
	 * Whether the effort is enough only for a part of it.
	 */
	boolean isPartial() {
		return upgrade.isPossible() && !levels(upgrade.affordable()).equals(levels(upgrade.wanted()));
	}

	/**
	 * What the planet pays, 0 if the game refuses the upgrade.
	 */
	double effort() {
		return upgrade.isPossible() ? upgrade.spent() : 0.0;
	}

	/**
	 * The level of a tech now and what it would become, such as "1.00 to 1.35". If the ships differ, there is only room
	 * for one of both: "to 1.35", or "1.00 - 1.35" if nothing changes.
	 */
	String level(Tech tech) {
		String now = range(users(upgrade.wanted(), tech).mapToDouble(ships -> ships.current().level(tech).value()));
		String next = upgrade.isPossible() ? range(users(upgrade.affordable(), tech).mapToDouble(ships -> ships.levels().level(tech).value())) : now;
		if (now.equals(next)) {
			return now;
		}
		if (next.contains(" ")) {
			return "in part";
		}
		return now.contains(" ") ? "to " + next : now + " to " + next;
	}

	private Stream<ShipUpgrade> users(List<ShipUpgrade> upgrades, Tech tech) {
		return upgrades.stream().filter(ships -> ships.type().uses(tech));
	}

	private List<TechLevels> levels(List<ShipUpgrade> upgrades) {
		return upgrades.stream().map(ShipUpgrade::levels).toList();
	}

	private String range(DoubleStream levels) {
		var all = levels.summaryStatistics();
		String lowest = new Amount(all.getMin()).text();
		String highest = new Amount(all.getMax()).text();
		return lowest.equals(highest) ? lowest : lowest + " - " + highest;
	}
}
