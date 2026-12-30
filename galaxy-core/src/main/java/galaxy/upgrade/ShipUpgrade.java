package galaxy.upgrade;

import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * An upgrade of some equal ships.
 *
 * @param current the levels they have
 * @param wanted  the levels they are to get; one that is lower than the current level leaves it as it is
 */
public record ShipUpgrade(ShipType type, int ships, TechLevels current, TechLevels wanted) {

	/**
	 * The effort for all the ships: 0 if no level gets higher.
	 */
	public double cost() {
		return type.upgradeCost(current, wanted) * ships;
	}

	public boolean isUseful() {
		return cost() > 0.0;
	}

	/**
	 * The levels the ships have afterwards.
	 */
	public TechLevels levels() {
		return type.upgraded(current, wanted);
	}

	/**
	 * As much of this upgrade as a share of its cost pays for.
	 */
	ShipUpgrade partly(double share) {
		return new ShipUpgrade(type, ships, current, current.partlyUpgradedTo(wanted, share));
	}
}
