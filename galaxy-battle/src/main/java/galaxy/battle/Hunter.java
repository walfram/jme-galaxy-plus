package galaxy.battle;

import galaxy.battle.report.Shot;
import galaxy.battle.report.Volley;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * One race's ships together with the enemy ships they fire at.
 */
final class Hunter {
	private final BattleShips ships;
	private final Targets targets;

	Hunter(BattleShips ships, Targets targets) {
		this.ships = ships;
		this.targets = targets;
	}

	void reload() {
		ships.reload();
	}

	int ready() {
		return ships.ready();
	}

	/**
	 * A ship fires all its guns, or fewer if it runs out of enemies it can hurt.
	 *
	 * @param shipNumber the ship's number among those ready to fire
	 * @return the volley, or nothing if the ship had nobody to fire at
	 */
	Optional<Volley> fire(int round, int shipNumber, RandomGenerator random) {
		if (targets.isEmpty()) {
			// only noticed on the race's turn: the draw that picked it counts, as in OpenGS
			ships.ceaseFire();
			return Optional.empty();
		}

		BattleGroup attacker = ships.takeReady(shipNumber);
		List<Shot> shots = new ArrayList<>();
		while (shots.size() < attacker.guns() && targets.canBeHurtBy(attacker)) {
			shots.add(targets.random(random).hitBy(attacker, random));
		}

		if (targets.isEmpty()) {
			ships.ceaseFire();
		} else if (!targets.canBeHurtBy(attacker)) {
			ships.disarmLastTaken();
		}
		return shots.isEmpty() ? Optional.empty() : Optional.of(new Volley(round, attacker.index(), shots));
	}
}
