package galaxy.battle;

import java.util.List;

/**
 * The races that take part in the battle: those that fire on another race, and those fired on.
 * There are none when no race can hurt any of its enemies, because then no battle takes place.
 */
final class InvolvedRaces {
	private final List<BattleRace> races;

	InvolvedRaces(List<BattleRace> races) {
		this.races = races;
	}

	List<BattleRace> value() {
		if (races.stream().noneMatch(this::canHurtAnEnemy)) {
			return List.of();
		}
		return races.stream().filter(this::involved).toList();
	}

	private boolean canHurtAnEnemy(BattleRace race) {
		return new Enemies(race, races).value().stream().anyMatch(race::canHurt);
	}

	private boolean involved(BattleRace race) {
		return races.stream().anyMatch(other -> race.hunts(other) || other.hunts(race));
	}
}
