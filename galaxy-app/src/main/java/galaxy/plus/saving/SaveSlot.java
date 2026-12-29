package galaxy.plus.saving;

import java.util.Optional;

/**
 * A place that keeps one game.
 */
public interface SaveSlot {

	/**
	 * Replaces the game kept before. If that fails, the one before is still there.
	 *
	 * @throws java.io.UncheckedIOException if the game can't be saved
	 */
	void write(PlayedGame game);

	/**
	 * Empty if nothing has been saved yet.
	 *
	 * @throws UnreadableSave if there is something, but it can't be used
	 */
	Optional<PlayedGame> read();
}
