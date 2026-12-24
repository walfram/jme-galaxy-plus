package galaxy.battle;

import galaxy.battle.report.BattleReport;
import galaxy.battle.report.BattleSide;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.Volley;

import java.util.List;

/**
 * A finished battle, ready to be reported.
 */
final class BattleOutcome {
	private final long seed;
	private final List<BattleRace> races;
	private final List<BattleRace> involved;
	private final List<Volley> volleys;

	/**
	 * @param races    every race present
	 * @param involved those that took part in the battle
	 */
	BattleOutcome(long seed, List<BattleRace> races, List<BattleRace> involved, List<Volley> volleys) {
		this.seed = seed;
		this.races = races;
		this.involved = involved;
		this.volleys = volleys;
	}

	BattleReport report() {
		return new BattleReport(seed, rounds(), sides(), groups(), volleys);
	}

	private int rounds() {
		return volleys.isEmpty() ? 0 : volleys.getLast().round();
	}

	private List<BattleSide> sides() {
		return races.stream()
				.map(race -> new BattleSide(race.id(), involved.contains(race), enemiesOf(race)))
				.toList();
	}

	private List<String> enemiesOf(BattleRace race) {
		return new Enemies(race, races).value().stream().map(BattleRace::id).toList();
	}

	private List<GroupState> groups() {
		return races.stream()
				.flatMap(race -> race.groups().stream()
						.map(group -> new GroupSnapshot(group, involved.contains(race)).state()))
				.toList();
	}
}
