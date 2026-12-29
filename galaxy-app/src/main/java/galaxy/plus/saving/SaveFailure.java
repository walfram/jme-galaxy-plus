package galaxy.plus.saving;

import java.util.Optional;

/**
 * The game couldn't be saved.
 *
 * @param turn      the game is in
 * @param savedTurn the turn in which this game was last saved, if ever
 */
public record SaveFailure(int turn, Optional<Integer> savedTurn) {

	/**
	 * What the player is told.
	 */
	public String text() {
		return "Turn %d couldn't be saved. You can play on, but if you leave the game now, %s.".formatted(turn, loss());
	}

	private String loss() {
		return savedTurn
				.map(saved -> saved == turn ? "you lose the latest orders of this turn" : "you go back to turn " + saved)
				.orElse("you lose it");
	}
}
