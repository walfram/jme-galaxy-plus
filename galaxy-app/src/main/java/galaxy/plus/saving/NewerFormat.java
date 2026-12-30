package galaxy.plus.saving;

/**
 * A game saved by a later version of the program. Nothing is wrong with it, but this version can't read it.
 */
final class NewerFormat extends RuntimeException {
	private static final long serialVersionUID = 1L;

	NewerFormat(int format, int known) {
		super("The saved game has format %d, but this version only knows formats up to %d".formatted(format, known));
	}
}
