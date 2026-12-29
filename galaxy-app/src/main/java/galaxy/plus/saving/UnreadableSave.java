package galaxy.plus.saving;

import java.util.Optional;

/**
 * There is a saved game, but it can't be used.
 */
public final class UnreadableSave extends RuntimeException {
	private static final long serialVersionUID = 1L;

	private final transient Optional<String> keptAs;

	/**
	 * @param keptAs the new name of the file; empty if it couldn't be put aside, so that the next save replaces it
	 */
	public UnreadableSave(Optional<String> keptAs, Throwable cause) {
		super("The saved game can't be read", cause);
		this.keptAs = keptAs;
	}

	public Optional<String> keptAs() {
		return keptAs;
	}
}
