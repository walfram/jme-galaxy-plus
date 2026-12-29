package galaxy.plus.widgets;

import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;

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

	void sendFleet(ShipGroupId member);

	/**
	 * Another race gets the whole fleet at once.
	 */
	void giveFleet(ShipGroupId member, RaceId recipient);
}
