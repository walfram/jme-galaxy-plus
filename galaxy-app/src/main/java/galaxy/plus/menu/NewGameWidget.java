package galaxy.plus.menu;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Spinner;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.widgets.WholeNumbers;
import galaxy.plus.widgets.Window;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * Asks for the options of a new game.
 */
public final class NewGameWidget extends Window {
	private static final float LABEL_WIDTH = 180f;
	private static final float VALUE_WIDTH = 100f;

	private final Spinner<Integer> races = new Spinner<>(new WholeNumbers(2, GeneratedGame.MOST_RACES, 5));
	// the map generator needs at least 3, for the homeworld and its two daughter worlds
	private final Spinner<Integer> planetsPerRace = new Spinner<>(new WholeNumbers(3, 20, 10));

	/**
	 * @param warning what starting a game costs, if anything
	 */
	public NewGameWidget(Optional<String> warning, Consumer<GameOptions> onStart, Runnable onCancel) {
		super("New game");

		Container form = addChild(new Container());
		addRow(form, "Number of races", races);
		addRow(form, "Planets per race", planetsPerRace);
		warning.ifPresent(this::addWarning);

		Container buttons = addChild(new Container());
		buttons.addChild(new Button("Start")).addClickCommands(source -> onStart.accept(options()));
		buttons.addChild(new Button("Cancel"), 1).addClickCommands(source -> onCancel.run());
	}

	private void addWarning(String text) {
		Label label = new Label(text);
		label.setMaxWidth(LABEL_WIDTH + VALUE_WIDTH);
		addChild(label);
	}

	private void addRow(Container form, String text, Spinner<Integer> value) {
		Label label = form.addChild(new Label(text));
		label.setPreferredSize(new Vector3f(LABEL_WIDTH, label.getPreferredSize().y, 0f));
		form.addChild(value, 1);
		value.setPreferredSize(new Vector3f(VALUE_WIDTH, value.getPreferredSize().y, 0f));
	}

	private GameOptions options() {
		return new GameOptions(races.getValue(), planetsPerRace.getValue());
	}
}
