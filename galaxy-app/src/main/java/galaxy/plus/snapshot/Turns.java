package galaxy.plus.snapshot;

/**
 * A number of turns as the player reads it.
 */
public record Turns(int number) {

	public String text() {
		return number == 1 ? "1 turn" : "%d turns".formatted(number);
	}
}
