package galaxy.plus.saving;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.UncheckedIOException;
import java.util.Optional;

/**
 * Saves a game without being asked, and knows how far back its last saved state is.
 */
public final class Autosave {
	private static final Logger logger = LoggerFactory.getLogger(Autosave.class);

	private final SaveSlot slot;
	private Optional<Integer> savedTurn;

	/**
	 * For a new game.
	 */
	public Autosave(SaveSlot slot) {
		this(slot, Optional.empty());
	}

	/**
	 * For a game that was saved before.
	 */
	public Autosave(SaveSlot slot, PlayedGame saved) {
		this(slot, Optional.of(saved.turn()));
	}

	private Autosave(SaveSlot slot, Optional<Integer> savedTurn) {
		this.slot = slot;
		this.savedTurn = savedTurn;
	}

	/**
	 * The player can play on without a saved game, so a failure isn't an exception.
	 *
	 * @return what went wrong, or empty if the game is saved
	 */
	public Optional<SaveFailure> save(PlayedGame game) {
		try {
			slot.write(game);
			savedTurn = Optional.of(game.turn());
			return Optional.empty();
		} catch (UncheckedIOException problem) {
			logger.error("Turn {} couldn't be saved", game.turn(), problem);
			return Optional.of(new SaveFailure(game.turn(), savedTurn));
		}
	}
}
