package galaxy.plus.menu;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.StartOffer;
import galaxy.plus.widgets.Window;

import java.util.function.Consumer;

/**
 * What the player can do first. "Continue game" is disabled if there is no saved game.
 */
public final class MainMenuWidget extends Window {
	private static final float WIDTH = 280f;

	public MainMenuWidget(StartOffer offer, Consumer<PlayedGame> onContinue, Runnable onNewGame, Runnable onSettings, Runnable onExit) {
		super("Galaxy Plus");
		offer.problem().ifPresent(this::addProblem);
		Button continuing = add(offer.continuing());
		continuing.setEnabled(offer.saved().isPresent());
		continuing.addClickCommands(source -> offer.saved().ifPresent(onContinue));
		add("New game").addClickCommands(source -> onNewGame.run());
		add("Settings").addClickCommands(source -> onSettings.run());
		add("Exit").addClickCommands(source -> onExit.run());
	}

	private void addProblem(String text) {
		Label label = new Label(text);
		label.setMaxWidth(WIDTH);
		addChild(label);
	}

	private Button add(String text) {
		Button button = addChild(new Button(text, new ElementId("menu.button")));
		button.setPreferredSize(new Vector3f(WIDTH, button.getPreferredSize().y, 0f));
		return button;
	}
}
