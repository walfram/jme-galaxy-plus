package galaxy.upgrade;

import galaxy.ship.ShipGroup;
import galaxy.ship.TechLevels;

/**
 * Every component the ships have, as high as the race can.
 */
public record HighestLevels() implements UpgradeTarget {

	@Override
	public TechLevels levelsFor(ShipGroup group, TechLevels available) {
		return group.type().fitted(available);
	}
}
