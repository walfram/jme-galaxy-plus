package galaxy.battle.report;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything that happened in one battle, in order: enough to print OpenGS's battle report, to
 * compute statistics, and to replay the battle shot by shot.
 * <p>
 * Plain data, so it can be saved and loaded with {@link BattleReportJson}.
 *
 * @param seed    the seed the battle's random numbers came from
 * @param rounds  rounds in which at least one ship fired; 0 when no battle took place
 * @param sides   every race present, sorted by race id
 * @param groups  every group present, in index order: by race, then in the order the fleet listed them
 * @param volleys every volley, in the order fired
 */
public record BattleReport(
		long seed,
		int rounds,
		List<BattleSide> sides,
		List<GroupState> groups,
		List<Volley> volleys
) {
	public BattleReport {
		sides = List.copyOf(sides);
		groups = List.copyOf(groups);
		volleys = List.copyOf(volleys);
		for (int i = 0; i < groups.size(); i++) {
			if (groups.get(i).index() != i) {
				throw new IllegalArgumentException("Group at position %d has index %d".formatted(i, groups.get(i).index()));
			}
		}
	}

	/**
	 * Whether any ship fired. When nobody could hurt anybody, no battle takes place.
	 */
	public boolean fought() {
		return rounds > 0;
	}

	public GroupState group(int index) {
		return groups.get(index);
	}

	public List<GroupState> groupsOf(String race) {
		return groups.stream().filter(group -> group.race().equals(race)).toList();
	}

	/**
	 * Races that fought.
	 */
	public List<String> fighters() {
		return sides.stream().filter(BattleSide::inBattle).map(BattleSide::race).toList();
	}

	/**
	 * Races that were present but didn't fight.
	 */
	public List<String> witnesses() {
		return sides.stream().filter(side -> !side.inBattle()).map(BattleSide::race).toList();
	}

	/**
	 * Races that fought and still have ships.
	 */
	public List<String> survivingFighters() {
		return fighters().stream().filter(race -> shipsLeft(race) > 0).toList();
	}

	/**
	 * Whether the battle ended with enemies still facing each other, because none could hurt the other.
	 */
	public boolean stalemate() {
		Set<String> alive = new HashSet<>(survivingFighters());
		return sides.stream()
				.filter(side -> alive.contains(side.race()))
				.anyMatch(side -> side.enemies().stream().anyMatch(alive::contains));
	}

	/**
	 * Races that fought and were left with no enemy; empty after a stalemate or when no battle took place.
	 */
	public List<String> winners() {
		if (!fought() || stalemate()) {
			return List.of();
		}
		return survivingFighters();
	}

	public long shipsBefore(String race) {
		return groupsOf(race).stream().mapToLong(GroupState::before).sum();
	}

	public long shipsLeft(String race) {
		return groupsOf(race).stream().mapToLong(GroupState::left).sum();
	}

	public long shotsTotal() {
		return volleys.stream().mapToLong(volley -> volley.shots().size()).sum();
	}

	public long shots(ShotResult result) {
		return volleys.stream()
				.flatMap(volley -> volley.shots().stream())
				.filter(shot -> shot.result() == result)
				.count();
	}
}
