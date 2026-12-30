package galaxy.plus.widgets.planet;

import galaxy.plus.snapshot.Goods;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;

/**
 * What a player can ask for about fleets. A fleet is found by one of its groups.
 */
public interface FleetOrders {

	/**
	 * Puts some or all ships of a group into a new fleet.
	 */
	void startFleet(ShipGroupId group, int ships, String name);

	/**
	 * Puts some or all ships of a group into a fleet at the same place.
	 */
	void joinFleet(ShipGroupId group, int ships, String name);

	/**
	 * Takes some or all ships of a group out of their fleet.
	 */
	void leaveFleet(ShipGroupId group, int ships);

	void renameFleet(ShipGroupId member, String name);

	/**
	 * Ends the fleet. Its groups stay where they are.
	 */
	void breakUpFleet(ShipGroupId member);

	/**
	 * Moves all groups to another fleet at the same place.
	 */
	void mergeFleet(ShipGroupId member, String into);

	void sendFleet(ShipGroupId member);

	/**
	 * Loads as much as there is and as fits, into the ships that don't carry something else.
	 */
	void loadFleet(ShipGroupId member, Goods goods);

	void unloadFleet(ShipGroupId member);

	/**
	 * Upgrades as far as the planet's effort allows.
	 */
	void upgradeFleet(ShipGroupId member, UpgradeTarget target);

	/**
	 * Takes all its ships apart.
	 */
	void scrapFleet(ShipGroupId member);

	/**
	 * Another race gets the whole fleet at once.
	 */
	void giveFleet(ShipGroupId member, RaceId recipient);
}
