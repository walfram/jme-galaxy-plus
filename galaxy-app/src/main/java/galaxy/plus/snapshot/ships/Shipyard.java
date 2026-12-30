package galaxy.plus.snapshot.ships;

import galaxy.Tech;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.snapshot.TechName;
import galaxy.ship.TechLevels;
import galaxy.upgrade.HighestLevel;
import galaxy.upgrade.HighestLevels;
import galaxy.upgrade.JointUpgrade;
import galaxy.upgrade.ShipUpgrade;
import galaxy.upgrade.UpgradeTarget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Where the player's ships can be upgraded, by the rules of {@link galaxy.order.UpgradeShipGroup} and
 * {@link galaxy.order.UpgradeFleet}: a planet of their own that has effort left.
 *
 * @param available the tech levels of the player
 * @param isOwn     whether the planet belongs to the player
 * @param effort    the planet has left this turn
 */
public record Shipyard(TechLevels available, boolean isOwn, double effort) {

	public Upgrades upgrades(ShipSelection ships) {
		double usable = isOwn && ships.groups().stream().allMatch(ShipGroupSnapshot::isStationed) ? effort : 0.0;
		List<Tech> techs = Arrays.stream(Tech.values()).filter(tech -> ships.groups().stream().anyMatch(group -> group.design().uses(tech))).toList();

		List<UpgradeOffer> offers = new ArrayList<>();
		for (Tech tech : techs) {
			UpgradeTarget target = new HighestLevel(tech);
			// a fleet can have ships without this tech, which stay as they are
			UpgradePlan plan = plan(ships, group -> group.design().uses(tech) ? wanted(group, target) : group.levels(), usable);
			offers.add(offer(new TechName(tech).text(), target, plan.level(tech), plan));
		}
		UpgradePlan all = plan(ships, group -> wanted(group, new HighestLevels()), usable);
		if (techs.size() > 1) {
			offers.add(offer("All", new HighestLevels(), all.isPartial() ? "in part" : "", all));
		}
		return new Upgrades(offers, note(ships, all.isUseful(), offers.stream().allMatch(UpgradeOffer::isPossible)));
	}

	private UpgradePlan plan(ShipSelection ships, Function<ShipGroupSnapshot, TechLevels> wanted, double usable) {
		return new UpgradePlan(new JointUpgrade(
				ships.parts().stream().map(part -> new ShipUpgrade(part.group().design(), part.ships(), part.group().levels(), wanted.apply(part.group()))).toList(),
				usable
		));
	}

	private TechLevels wanted(ShipGroupSnapshot group, UpgradeTarget target) {
		return target.levelsFor(group.design(), group.levels(), available);
	}

	private UpgradeOffer offer(String name, UpgradeTarget target, String level, UpgradePlan plan) {
		return new UpgradeOffer(name, target, level, plan.effort());
	}

	private String note(ShipSelection ships, boolean canImprove, boolean isAllPossible) {
		if (!canImprove) {
			return "";
		}
		if (!isOwn) {
			return "Your research allows higher levels. Ships are upgraded at your own planets.";
		}
		if (!ships.groups().stream().allMatch(ShipGroupSnapshot::isStationed)) {
			return "Your research allows higher levels. Ships that are to leave can't be upgraded.";
		}
		if (effort <= 0.0) {
			return "Your research allows higher levels, but this planet has no effort left this turn.";
		}
		String rule = ships.fleet().isPresent() && !isAllPossible ? "An upgrade of a fleet must improve all its ships." : "What it makes this turn gets less.";
		return "The planet has %s effort left. %s Upgraded ships can't fight or leave this turn.".formatted(new Amount(effort).text(), rule);
	}
}
