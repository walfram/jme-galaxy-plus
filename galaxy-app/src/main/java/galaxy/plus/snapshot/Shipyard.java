package galaxy.plus.snapshot;

import galaxy.Tech;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.upgrade.HighestLevel;
import galaxy.upgrade.HighestLevels;
import galaxy.upgrade.UpgradeTarget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Where the player's ships can be upgraded, by the rules of {@link galaxy.order.UpgradeShipGroup}: a planet of their
 * own that has effort left.
 *
 * @param available the tech levels of the player
 * @param isOwn     whether the planet belongs to the player
 * @param effort    the planet has left this turn
 */
public record Shipyard(TechLevels available, boolean isOwn, double effort) {

	/**
	 * @param ships how many ships of the group to upgrade
	 */
	public Upgrades upgrades(ShipGroupSnapshot group, int ships) {
		ShipType design = group.design();
		TechLevels fitted = design.fitted(available);
		List<Tech> techs = Arrays.stream(Tech.values()).filter(design::uses).toList();
		double usable = isOwn && group.isStationed() ? effort : 0.0;

		List<UpgradeOffer> offers = new ArrayList<>();
		for (Tech tech : techs) {
			TechLevels wanted = group.levels().max(group.levels().with(tech, fitted.level(tech)));
			TechLevels reached = affordable(group, wanted, ships, usable);
			String from = new Amount(group.levels().level(tech).value()).text();
			String to = new Amount(reached.level(tech).value()).text();
			offers.add(offer(name(tech), new HighestLevel(tech), from.equals(to) ? from : from + " to " + to, group, reached, ships, usable));
		}
		TechLevels highest = group.levels().max(fitted);
		if (techs.size() > 1) {
			TechLevels reached = affordable(group, highest, ships, usable);
			String level = usable > 0.0 && !reached.equals(highest) ? "in part" : "";
			offers.add(offer("All", new HighestLevels(), level, group, reached, ships, usable));
		}
		return new Upgrades(offers, note(group, design.upgradeCost(group.levels(), highest) > 0.0));
	}

	/**
	 * If the effort isn't enough, the ships get a part of the upgrade.
	 */
	private TechLevels affordable(ShipGroupSnapshot group, TechLevels wanted, int ships, double usable) {
		double cost = cost(group, wanted, ships);
		return usable < cost ? group.levels().partlyUpgradedTo(wanted, usable / cost) : wanted;
	}

	/**
	 * The levels of a part are rounded, so they can be worth a little more than the effort. The planet doesn't pay more
	 * than it has.
	 */
	private UpgradeOffer offer(String name, UpgradeTarget target, String level, ShipGroupSnapshot group, TechLevels reached, int ships, double usable) {
		return new UpgradeOffer(name, target, level, Math.min(usable, cost(group, reached, ships)));
	}

	private double cost(ShipGroupSnapshot group, TechLevels wanted, int ships) {
		return group.design().upgradeCost(group.levels(), wanted) * ships;
	}

	private String name(Tech tech) {
		return switch (tech) {
			case ENGINES -> "Engines";
			case WEAPONS -> "Weapons";
			case SHIELDS -> "Shields";
			case CARGO -> "Cargo";
		};
	}

	private String note(ShipGroupSnapshot group, boolean canImprove) {
		if (!canImprove) {
			return "";
		}
		if (!isOwn) {
			return "Your research allows higher levels. Ships are upgraded at your own planets.";
		}
		if (!group.isStationed()) {
			return "Your research allows higher levels. Ships that are to leave can't be upgraded.";
		}
		if (effort <= 0.0) {
			return "Your research allows higher levels, but this planet has no effort left this turn.";
		}
		return "The planet has %s effort left. What it makes this turn gets less. Upgraded ships can't fight or leave this turn."
				.formatted(new Amount(effort).text());
	}
}
