package galaxy.upgrade;

import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;

/**
 * What a player wants a ship group to be upgraded to.
 */
public interface UpgradeTarget {

	/**
	 * The levels the group should reach. A level lower than the group's own is allowed, and leaves that
	 * one as it is.
	 *
	 * @param available the levels of the group's race
	 * @throws IllegalArgumentException if ships of this type, or the race's levels, don't allow it
	 */
	TechLevels levelsFor(ShipGroup group, TechLevels available);

}
