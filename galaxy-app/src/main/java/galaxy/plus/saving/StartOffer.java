package galaxy.plus.saving;

import java.util.Optional;

/**
 * What the player finds in the main menu.
 *
 * @param saved   the game they can continue
 * @param problem why there is none, if there should be one
 */
public record StartOffer(Optional<PlayedGame> saved, Optional<String> problem) {

	public StartOffer(PlayedGame saved) {
		this(Optional.of(saved), Optional.empty());
	}

	/**
	 * Nothing was saved yet.
	 */
	public StartOffer() {
		this(Optional.empty(), Optional.empty());
	}

	public StartOffer(UnreadableSave problem) {
		this(Optional.empty(), Optional.of("Your saved game can't be read, so you can't continue it. "
				+ problem.keptAs().map("The file was kept as %s."::formatted).orElse("A new game will replace it.")));
	}

	public String continuing() {
		return "Continue game" + saved.map(game -> " (turn %d)".formatted(game.turn())).orElse("");
	}

	/**
	 * What a new game costs, if anything.
	 */
	public Optional<String> warning() {
		return saved.map(game -> "This replaces your saved game, which is in turn %d.".formatted(game.turn()));
	}
}
