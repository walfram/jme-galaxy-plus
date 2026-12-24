package galaxy.battle;

import galaxy.battle.report.Volley;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * The rounds of a battle, fought until no ship is left that can hurt an enemy.
 */
final class BattleRounds {
	private static final Logger logger = getLogger(BattleRounds.class);

	private final List<BattleRace> involved;
	private final RandomGenerator random;

	BattleRounds(List<BattleRace> involved, RandomGenerator random) {
		this.involved = involved;
		this.random = random;
	}

	/**
	 * Fights all rounds. The groups of the involved races lose their destroyed ships.
	 *
	 * @return every volley, in the order fired
	 */
	List<Volley> volleys() {
		List<Volley> volleys = new ArrayList<>();
		Hunters hunters = hunters();
		hunters.reload();
		for (int round = 1; hunters.ready() > 0; round++) {
			logger.debug("Round {}: {} ships to fire", round, hunters.ready());
			while (hunters.ready() > 0) {
				hunters.fire(round, random).ifPresent(volleys::add);
			}
			hunters.reload();
		}
		return List.copyOf(volleys);
	}

	private Hunters hunters() {
		Map<BattleRace, BattleShips> ships = new LinkedHashMap<>();
		for (BattleRace race : involved) {
			ships.put(race, new BattleShips(race.groups()));
		}

		List<Hunter> hunters = new ArrayList<>();
		ships.forEach((race, own) -> {
			List<BattleShips> enemies = new Enemies(race, involved).value().stream().map(ships::get).toList();
			if (!enemies.isEmpty()) {
				hunters.add(new Hunter(own, new Targets(enemies)));
			}
		});
		return new Hunters(hunters);
	}
}
