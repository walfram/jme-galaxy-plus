package galaxy.plus.menu;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.widgets.Window;

/**
 * What the player can do first. A game can't be continued and there are no settings yet, so these buttons are disabled.
 */
public final class MainMenuWidget extends Window {
	private static final float WIDTH = 280f;

	public MainMenuWidget(Runnable onNewGame, Runnable onExit) {
		super("Galaxy Plus");
		add("Continue game").setEnabled(false);
		add("New game").addClickCommands(source -> onNewGame.run());
		add("Settings").setEnabled(false);
		add("Exit").addClickCommands(source -> onExit.run());
	}

	private Button add(String text) {
		Button button = addChild(new Button(text, new ElementId("menu.button")));
		button.setPreferredSize(new Vector3f(WIDTH, button.getPreferredSize().y, 0f));
		return button;
	}
}
