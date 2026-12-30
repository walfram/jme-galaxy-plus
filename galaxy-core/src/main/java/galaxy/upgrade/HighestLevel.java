package galaxy.upgrade;

import galaxy.Tech;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * One tech, as high as the race can.
 */
public record HighestLevel(Tech tech) implements UpgradeTarget {

	@Override
	public TechLevels levelsFor(ShipType type, TechLevels current, TechLevels available) {
		return new ChosenLevel(tech, available.level(tech)).levelsFor(type, current, available);
	}
}
