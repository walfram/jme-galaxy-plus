package galaxy.battle;

import galaxy.Diplomacy;
import galaxy.Race;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * One race's groups in a battle, and the bookkeeping for picking attackers and targets ship by
 * ship. Port of OpenGS's {@code objects.battle.BattleRace}; kept close to it, so our battles can be
 * compared with OpenGS's {@code BatSim}.
 * <p>
 * Ships are kept in one array, one entry per ship pointing at its group:
 * <pre>
 * [0, attackersCount)                 armed ships that haven't fired this round
 * [attackersCount, armedShipsCount)   armed ships that have fired this round
 * [armedShipsCount, shipsCount)       unarmed ships, and armed ships that can no longer hurt anyone
 * </pre>
 */
final class BattleRace {
	private static final Comparator<BattleRace> MOST_SHIPS_FIRST =
			(a, b) -> Integer.compare(b.shipsCount, a.shipsCount);
	private static final Comparator<BattleGroup> STRONGEST_DEFENCE_FIRST =
			(a, b) -> Double.compare(b.defence(), a.defence());

	private final Race race;
	private final List<BattleGroup> groups = new ArrayList<>();
	private boolean armed;
	private boolean inBattle;
	private List<BattleRace> enemies = List.of();

	private int armedGroupsCount;
	private BattleGroup[] ships;
	private int shipsCount;
	private int armedShipsCount;
	private int attackersCount;

	private double maxOffence;
	private BattleGroup maxOffenceGroup;
	private BattleGroup[] defenceSortedGroups;
	private int minDefenceIndex;

	BattleRace(Race race) {
		this.race = race;
	}

	void addGroup(BattleGroup group) {
		groups.add(group);
		if (group.guns() > 0) {
			armed = true;
		}
		shipsCount += group.left;
	}

	Race race() {
		return race;
	}

	List<BattleGroup> groups() {
		return Collections.unmodifiableList(groups);
	}

	boolean hasGroups() {
		return !groups.isEmpty();
	}

	boolean isArmed() {
		return armed;
	}

	boolean inBattle() {
		return inBattle;
	}

	void leaveBattle() {
		inBattle = false;
	}

	List<BattleRace> enemies() {
		return enemies;
	}

	boolean hasAttackers() {
		return armedShipsCount > 0;
	}

	double maxOffence() {
		return maxOffence;
	}

	BattleGroup minDefenceGroup() {
		return minDefenceIndex < 0 ? null : defenceSortedGroups[minDefenceIndex];
	}

	/**
	 * An armed race fires on every race it is at war with, and on every armed race at war with it.
	 * Both sides of such a pair are then in the battle.
	 */
	void initEnemies(Collection<BattleRace> races) {
		List<BattleRace> found = new ArrayList<>();
		if (hasGroups() && armed) {
			for (BattleRace target : races) {
				if (target != this && target.hasGroups()
						&& (atWar(race, target.race) || target.armed && atWar(target.race, race))) {
					found.add(target);
					target.inBattle = true;
				}
			}
		}
		if (!found.isEmpty()) {
			inBattle = true;
		}
		found.sort(MOST_SHIPS_FIRST);
		enemies = List.copyOf(found);
	}

	private static boolean atWar(Race race, Race other) {
		return race.statusWith(other) == Diplomacy.WAR;
	}

	/**
	 * Puts armed groups first, sorts groups by defence and lays out the ship array.
	 */
	void initGroupsState() {
		shipsCount = 0;
		for (BattleGroup group : groups) {
			shipsCount += group.group().groupSize();
		}
		ships = new BattleGroup[shipsCount];

		armedGroupsCount = 0;
		for (int i = 0; i < groups.size(); i++) {
			if (groups.get(i).guns() > 0) {
				if (armedGroupsCount < i) {
					Collections.swap(groups, armedGroupsCount, i);
				}
				armedGroupsCount++;
			}
		}

		defenceSortedGroups = groups.toArray(new BattleGroup[0]);
		Arrays.sort(defenceSortedGroups, STRONGEST_DEFENCE_FIRST);

		shipsCount = 0;
		for (int i = 0; i < armedGroupsCount; i++) {
			BattleGroup group = groups.get(i);
			for (int j = group.group().groupSize(); j > 0; j--) {
				ships[shipsCount++] = group;
			}
		}
		armedShipsCount = shipsCount;
		for (int i = armedGroupsCount; i < groups.size(); i++) {
			BattleGroup group = groups.get(i);
			for (int j = group.group().groupSize(); j > 0; j--) {
				ships[shipsCount++] = group;
			}
		}

		for (BattleGroup group : groups) {
			group.left = group.group().groupSize();
		}
		calcMaxOffence();
		minDefenceIndex = groups.size() - 1;
	}

	/**
	 * Start of a round: every armed ship may fire again.
	 */
	void recharge() {
		attackersCount = armedShipsCount;
	}

	int attackersCount() {
		return attackersCount;
	}

	int shipsCount() {
		return shipsCount;
	}

	BattleGroup targetShip(int shipNumber) {
		return ships[shipNumber];
	}

	/**
	 * Takes the ship that fires next out of this round's attackers.
	 */
	BattleGroup selectAttacker(int shipNumber) {
		attackersCount--;
		BattleGroup ship = ships[shipNumber];
		ships[shipNumber] = ships[attackersCount];
		ships[attackersCount] = ship;
		return ship;
	}

	/**
	 * Removes the ship just selected by {@link #selectAttacker} from the attackers for good,
	 * because it can no longer hurt any enemy. It stays a target.
	 */
	void removeAttacker() {
		int shipNumber = attackersCount;
		armedShipsCount--;
		BattleGroup ship = ships[shipNumber];
		ships[shipNumber] = ships[armedShipsCount];
		ships[armedShipsCount] = ship;
	}

	/**
	 * Removes a destroyed ship.
	 *
	 * @return whether the ship was an attacker that hadn't fired yet this round
	 */
	boolean removeShip(BattleGroup targetGroup, int shipNumber) {
		targetGroup.left--;
		boolean result = shipNumber < attackersCount;
		if (shipNumber < armedShipsCount) {
			if (result) {
				attackersCount--;
				ships[shipNumber] = ships[attackersCount];
				shipNumber = attackersCount;
			}
			armedShipsCount--;
			ships[shipNumber] = ships[armedShipsCount];
			shipNumber = armedShipsCount;
			if (targetGroup.left == 0 && targetGroup == maxOffenceGroup) {
				calcMaxOffence();
			}
		}
		shipsCount--;
		ships[shipNumber] = ships[shipsCount];
		if (targetGroup.left == 0 && targetGroup == defenceSortedGroups[minDefenceIndex]) {
			do {
				minDefenceIndex--;
			}
			while (minDefenceIndex >= 0 && defenceSortedGroups[minDefenceIndex].left == 0);
		}
		return result;
	}

	private void calcMaxOffence() {
		maxOffence = BattleGroup.MIN_OFFENCE;
		maxOffenceGroup = null;
		for (int i = 0; i < armedGroupsCount; i++) {
			BattleGroup group = groups.get(i);
			if (group.left != 0 && group.offence() > maxOffence) {
				maxOffence = group.offence();
				maxOffenceGroup = group;
			}
		}
	}

	@Override
	public String toString() {
		return "BattleRace(%s, ships=%d, armed=%d)".formatted(race.raceId().value(), shipsCount, armedShipsCount);
	}
}
