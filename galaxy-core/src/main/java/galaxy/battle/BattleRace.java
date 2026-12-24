package galaxy.battle;

import galaxy.Race;

import java.util.List;

/**
 * A race present at a battle, with its ship groups. Knows whom it fires on and whom it can hurt.
 */
final class BattleRace {
	private final Race race;
	private final List<BattleGroup> groups;
	private final Hostility hostility;

	BattleRace(Race race, List<BattleGroup> groups, Hostility hostility) {
		this.race = race;
		this.groups = List.copyOf(groups);
		this.hostility = hostility;
	}

	String id() {
		return race.raceId().value();
	}

	List<BattleGroup> groups() {
		return groups;
	}

	/**
	 * Ships at the start of the battle.
	 */
	int fleetSize() {
		return groups.stream().mapToInt(group -> group.group().groupSize()).sum();
	}

	/**
	 * Whether this race fires on the other. An armed race fires on every race it is at war with, and
	 * on every armed race at war with it.
	 */
	boolean hunts(BattleRace other) {
		return other != this && armed() && !other.groups.isEmpty()
				&& (atWarWith(other) || other.armed() && other.atWarWith(this));
	}

	/**
	 * Whether any of this race's groups could get through the shields of any group of the other.
	 */
	boolean canHurt(BattleRace other) {
		return groups.stream()
				.filter(BattleGroup::armed)
				.anyMatch(attacker -> other.groups.stream().anyMatch(attacker::canHurt));
	}

	private boolean armed() {
		return groups.stream().anyMatch(BattleGroup::armed);
	}

	private boolean atWarWith(BattleRace other) {
		return hostility.atWar(race, other.race);
	}

	@Override
	public String toString() {
		return "BattleRace(%s, groups=%d)".formatted(id(), groups.size());
	}
}
