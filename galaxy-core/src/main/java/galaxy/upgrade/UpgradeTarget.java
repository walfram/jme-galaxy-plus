package galaxy.upgrade;

import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * What a player wants ships to be upgraded to.
 */
public interface UpgradeTarget {

	/**
	 * The levels the ships should reach. A level lower than their own is allowed, and leaves that one as it is.
	 *
	 * @param current   the levels of the ships
	 * @param available the levels of their race
	 * @throws IllegalArgumentException if ships of this type, or the race's levels, don't allow it
	 */
	TechLevels levelsFor(ShipType type, TechLevels current, TechLevels available);

}
