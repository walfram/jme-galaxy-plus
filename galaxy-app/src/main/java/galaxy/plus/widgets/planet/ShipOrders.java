package galaxy.plus.widgets.planet;

import galaxy.plus.snapshot.Goods;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;

/**
 * What a player can ask for in the list of ship groups. Apart from {@link #stay}, it is for some or all ships of a group.
 */
public interface ShipOrders {

	void send(ShipGroupId group, int ships);

	/**
	 * The group is not to leave after all, and neither is the fleet it is in.
	 */
	void stay(ShipGroupId group);

	/**
	 * Loads as much as there is and as fits.
	 */
	void load(ShipGroupId group, int ships, Goods goods);

	void unload(ShipGroupId group, int ships);

	/**
	 * Upgrades as far as the planet's effort allows.
	 */
	void upgrade(ShipGroupId group, int ships, UpgradeTarget target);

	/**
	 * Takes ships apart.
	 */
	void scrap(ShipGroupId group, int ships);

	/**
	 * Another race gets the ships at once.
	 */
	void give(ShipGroupId group, int ships, RaceId recipient);
}
