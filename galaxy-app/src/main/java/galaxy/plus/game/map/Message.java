package galaxy.plus.game.map;

import galaxy.plus.saving.SaveFailure;
import galaxy.plus.snapshot.Ending;

/**
 * Something important the player is told over the map.
 *
 * @param stay the text of the button that stays in the game
 */
public record Message(String title, String text, String stay) {

	public Message(Ending ending) {
		this(ending.title(), ending.text(), ending.stay());
	}

	public Message(SaveFailure failure) {
		this("The game isn't saved", failure.text(), "Play on");
	}
}
