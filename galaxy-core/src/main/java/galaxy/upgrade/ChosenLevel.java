package galaxy.upgrade;

import galaxy.Tech;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevel;
import galaxy.ship.TechLevels;

/**
 * One tech, to a level the player chose. It is rounded, as all levels of ships are.
 */
public record ChosenLevel(Tech tech, TechLevel level) implements UpgradeTarget {

	public ChosenLevel(Tech tech, double level) {
		this(tech, new TechLevel(level));
	}

	@Override
	public TechLevels levelsFor(ShipType type, TechLevels current, TechLevels available) {
		if (!type.uses(tech)) {
			throw new IllegalArgumentException("Ships of type %s have no %s to upgrade".formatted(type.name(), tech));
		}

		TechLevel wanted = level.rounded();
		TechLevel highest = available.level(tech).rounded();
		if (wanted.value() > highest.value()) {
			throw new IllegalArgumentException("Cannot upgrade %s to %s, the race has only %s".formatted(tech, wanted.value(), highest.value()));
		}

		return current.with(tech, wanted);
	}
}
