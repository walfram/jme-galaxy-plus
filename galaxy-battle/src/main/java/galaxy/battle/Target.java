package galaxy.battle;

import galaxy.battle.report.Shot;
import galaxy.battle.report.ShotResult;
import org.slf4j.Logger;

import java.util.random.RandomGenerator;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * One ship being shot at.
 *
 * @param ships      the ships of its race
 * @param shipNumber its number among them
 */
record Target(BattleShips ships, int shipNumber) {
	private static final Logger logger = getLogger(Target.class);

	/**
	 * One gun of the attacker fires at this ship, and may destroy it.
	 */
	Shot hitBy(BattleGroup attacker, RandomGenerator random) {
		BattleGroup group = ships.group(shipNumber);
		ShotResult result = attacker.fire(group, random);
		logger.trace("{} fires on {}: {}", attacker, group, result);
		if (result == ShotResult.DESTROYED) {
			ships.destroy(shipNumber);
		}
		return new Shot(group.index(), result);
	}
}
