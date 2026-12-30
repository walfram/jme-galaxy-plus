package galaxy.plus.snapshot.ships;

import galaxy.Tech;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.TechLevels;

import java.util.List;
import java.util.function.Function;
import java.util.stream.DoubleStream;

/**
 * One upgrade of some ships. If the effort isn't enough, all of them get the same part of it.
 *
 * @param wanted the levels each group is to get
 * @param usable the effort there is for it, 0 if the ships can't be upgraded here
 */
record UpgradePlan(ShipSelection ships, Function<ShipGroupSnapshot, TechLevels> wanted, double usable) {

	/**
	 * Whether it improves any of the ships.
	 */
	boolean isUseful() {
		return ships.parts().stream().anyMatch(part -> cost(part, wanted.apply(part.group())) > 0.0);
	}

	/**
	 * The game refuses an upgrade that doesn't improve every group.
	 */
	boolean isPossible() {
		return usable > 0.0 && ships.parts().stream().allMatch(part -> cost(part, wanted.apply(part.group())) > 0.0);
	}

	/**
	 * Whether the effort is enough for all of it.
	 */
	boolean isComplete() {
		return ships.groups().stream().allMatch(group -> reached(group).equals(wanted.apply(group)));
	}

	/**
	 * What the planet pays. The levels of a part are rounded, so they can be worth a little more than the effort, but the
	 * planet doesn't pay more than it has.
	 */
	double effort() {
		return isPossible() ? Math.min(usable, ships.parts().stream().mapToDouble(part -> cost(part, reached(part.group()))).sum()) : 0.0;
	}

	/**
	 * The level of a tech now and what it would become, such as "1.00 to 1.35". If the ships differ, there is only room
	 * for one of both: "to 1.35", or "1.00 - 1.35" if nothing changes.
	 */
	String level(Tech tech) {
		List<ShipGroupSnapshot> users = ships.groups().stream().filter(group -> group.design().uses(tech)).toList();
		String now = range(users.stream().mapToDouble(group -> group.levels().level(tech).value()));
		String next = range(users.stream().mapToDouble(group -> reached(group).level(tech).value()));
		if (now.equals(next)) {
			return now;
		}
		if (next.contains(" ")) {
			return "in part";
		}
		return now.contains(" ") ? "to " + next : now + " to " + next;
	}

	private String range(DoubleStream levels) {
		var all = levels.summaryStatistics();
		String lowest = new Amount(all.getMin()).text();
		String highest = new Amount(all.getMax()).text();
		return lowest.equals(highest) ? lowest : lowest + " - " + highest;
	}

	private TechLevels reached(ShipGroupSnapshot group) {
		if (!isPossible()) {
			return group.levels();
		}
		double cost = ships.parts().stream().mapToDouble(part -> cost(part, wanted.apply(part.group()))).sum();
		return usable < cost ? group.levels().partlyUpgradedTo(wanted.apply(group), usable / cost) : wanted.apply(group);
	}

	private double cost(ShipSelection.Part part, TechLevels levels) {
		return part.group().design().upgradeCost(part.group().levels(), levels) * part.ships();
	}
}
