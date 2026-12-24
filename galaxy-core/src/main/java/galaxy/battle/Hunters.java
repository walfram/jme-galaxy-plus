package galaxy.battle;

import galaxy.battle.report.Volley;

import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * All races that fire in a battle. Their ships take turns in random order, all races mixed.
 */
final class Hunters {
	private final List<Hunter> hunters;

	Hunters(List<Hunter> hunters) {
		this.hunters = List.copyOf(hunters);
	}

	/**
	 * Start of a round: every ship that can still hurt an enemy may fire again.
	 */
	void reload() {
		hunters.forEach(Hunter::reload);
	}

	/**
	 * Ships that haven't fired yet this round.
	 */
	int ready() {
		return hunters.stream().mapToInt(Hunter::ready).sum();
	}

	/**
	 * One random ship takes its turn.
	 *
	 * @return its volley, or nothing if it had nobody to fire at
	 */
	Optional<Volley> fire(int round, RandomGenerator random) {
		int number = random.nextInt(ready());
		for (Hunter hunter : hunters) {
			if (number < hunter.ready()) {
				return hunter.fire(round, number, random);
			}
			number -= hunter.ready();
		}
		throw new IllegalStateException("No ship is ready to fire");
	}
}
