package galaxy.upgrade;

import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * Every component the ships have, as high as the race can.
 */
public record HighestLevels() implements UpgradeTarget {

	@Override
	public TechLevels levelsFor(ShipType type, TechLevels current, TechLevels available) {
		return type.fitted(available);
	}
}
