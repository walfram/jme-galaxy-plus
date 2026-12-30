package galaxy.plus.saving;

import java.util.Optional;

/**
 * There is a saved game, but it can't be used.
 */
public final class UnreadableSave extends RuntimeException {
	private static final long serialVersionUID = 1L;

	private final transient Optional<String> keptAs;

	/**
	 * @param reason what the player is told, such as "Your saved game can't be read"
	 * @param keptAs the new name of the file; empty if it couldn't be put aside, so that the next save replaces it
	 */
	public UnreadableSave(String reason, Optional<String> keptAs, Throwable cause) {
		super(reason, cause);
		this.keptAs = keptAs;
	}

	public Optional<String> keptAs() {
		return keptAs;
	}
}
