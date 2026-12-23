package galaxy.battle;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

/**
 * The surviving ships of one race during a battle, both as attackers and as targets.
 * <p>
 * Ships are kept in one array, one entry per ship pointing at its group, so that a random ship can
 * be picked by number:
 * <pre>
 * [0, ready)       armed ships that haven't fired this round
 * [ready, armed)   armed ships that have fired this round
 * [armed, count)   unarmed ships, and armed ships that can no longer hurt anyone
 * </pre>
 * The order within the array decides which ship a random number picks. It is the same as in OpenGS's
 * {@code objects.battle.BattleRace}, so battles can be compared.
 */
final class BattleShips {
	private final BattleGroup[] ships;
	private final Deque<BattleGroup> weakestFirst;

	private int ready;
	private int armed;
	private int count;

	BattleShips(List<BattleGroup> groups) {
		List<BattleGroup> ordered = new ArmedFirst(groups).value();
		this.ships = ordered.stream()
				.flatMap(group -> Stream.generate(() -> group).limit(group.left()))
				.toArray(BattleGroup[]::new);
		this.weakestFirst = new ArrayDeque<>(
				groups.stream().sorted(Comparator.comparingDouble(BattleGroup::defence)).toList()
		);
		this.armed = groups.stream().filter(BattleGroup::armed).mapToInt(BattleGroup::left).sum();
		this.count = ships.length;
	}

	/**
	 * Start of a round: every armed ship may fire again.
	 */
	void reload() {
		ready = armed;
	}

	int ready() {
		return ready;
	}

	int count() {
		return count;
	}

	BattleGroup group(int shipNumber) {
		return ships[shipNumber];
	}

	boolean canBeHurtBy(BattleGroup attacker) {
		return !weakestFirst.isEmpty() && attacker.canHurt(weakestFirst.getFirst());
	}

	/**
	 * Takes the ship that fires next out of those ready to fire.
	 */
	BattleGroup takeReady(int shipNumber) {
		ready--;
		swap(shipNumber, ready);
		return ships[ready];
	}

	/**
	 * The ship just taken by {@link #takeReady} never fires again, because it can no longer hurt any
	 * enemy. It stays a target.
	 */
	void disarmLastTaken() {
		armed--;
		swap(ready, armed);
	}

	/**
	 * No ship fires again, because no enemy is left.
	 */
	void ceaseFire() {
		ready = 0;
		armed = 0;
	}

	/**
	 * Removes a destroyed ship. The gap is filled with the last ship of its part of the array, and
	 * the gap that leaves with the last ship of the next part.
	 */
	void destroy(int shipNumber) {
		BattleGroup group = ships[shipNumber];
		int gap = shipNumber;
		if (gap < ready) {
			ready--;
			ships[gap] = ships[ready];
			gap = ready;
		}
		if (gap < armed) {
			armed--;
			ships[gap] = ships[armed];
			gap = armed;
		}
		count--;
		ships[gap] = ships[count];

		group.loseShip();
		while (!weakestFirst.isEmpty() && weakestFirst.getFirst().left() == 0) {
			weakestFirst.removeFirst();
		}
	}

	private void swap(int first, int second) {
		BattleGroup ship = ships[first];
		ships[first] = ships[second];
		ships[second] = ship;
	}
}
