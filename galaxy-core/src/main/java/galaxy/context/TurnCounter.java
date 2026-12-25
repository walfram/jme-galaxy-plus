package galaxy.context;

/**
 * Counts the turns of a game. As in OpenGS, a new game is at turn 0, where players give their first orders,
 * and each run of a turn starts the next one.
 */
public final class TurnCounter {
	private int number;

	public TurnCounter(int number) {
		if (number < 0) {
			throw new IllegalArgumentException("Turn number can't be negative, but is " + number);
		}
		this.number = number;
	}

	public TurnCounter() {
		this(0);
	}

	public int number() {
		return number;
	}

	public void startNext() {
		number++;
	}
}
