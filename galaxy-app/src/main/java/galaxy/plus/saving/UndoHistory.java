package galaxy.plus.saving;

import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

/**
 * The game as it was before each order of the current turn, so that orders can be taken back, the last one first.
 */
public final class UndoHistory {
	private final Deque<Step> steps = new ArrayDeque<>();

	/**
	 * Gives an order and remembers the game before it. If the order is refused, there is nothing to take back.
	 *
	 * @param what  the order does, such as "sending 3 x Drone"
	 * @param order changes the game, or throws an exception
	 */
	public void record(String what, PlayedGame game, Runnable order) {
		ObjectNode before = JsonNodeFactory.instance.objectNode();
		game.serializeTo(before);
		order.run();
		steps.push(new Step(what, before));
	}

	/**
	 * What the last order did, or empty if there is nothing to take back.
	 */
	public Optional<String> last() {
		return Optional.ofNullable(steps.peek()).map(Step::what);
	}

	/**
	 * Forgets the last order.
	 *
	 * @return the game before it, or empty if there is nothing to take back
	 */
	public Optional<PlayedGame> takeBack() {
		return Optional.ofNullable(steps.poll()).map(step -> new PlayedGame(step.before()));
	}

	/**
	 * When a turn has ended, its orders stay as they are.
	 */
	public void clear() {
		steps.clear();
	}

	private record Step(String what, ObjectNode before) {
	}
}
