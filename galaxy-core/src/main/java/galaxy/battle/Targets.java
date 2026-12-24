package galaxy.battle;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * The surviving ships of all enemies of a race.
 */
final class Targets {
	private final List<BattleShips> enemies;

	Targets(List<BattleShips> enemies) {
		this.enemies = List.copyOf(enemies);
	}

	boolean isEmpty() {
		return count() == 0;
	}

	boolean canBeHurtBy(BattleGroup attacker) {
		return enemies.stream().anyMatch(ships -> ships.canBeHurtBy(attacker));
	}

	/**
	 * A random enemy ship. Every ship is equally likely, whatever its race.
	 */
	Target random(RandomGenerator random) {
		int number = random.nextInt(count());
		for (BattleShips ships : enemies) {
			if (number < ships.count()) {
				return new Target(ships, number);
			}
			number -= ships.count();
		}
		throw new IllegalStateException("No target left");
	}

	private int count() {
		return enemies.stream().mapToInt(BattleShips::count).sum();
	}
}
