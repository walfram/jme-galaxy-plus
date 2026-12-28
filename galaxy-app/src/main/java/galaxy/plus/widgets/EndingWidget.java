package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.Ending;

/**
 * Tells how the game has ended for the player, who can stay or go to the main menu.
 */
public final class EndingWidget extends Window {
	private static final float WIDTH = 360f;

	private final Label text = new Label("");
	private final Button stay = new Button("");

	public EndingWidget(Runnable onStay, Runnable onLeave) {
		super("");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		text.setMaxWidth(WIDTH);
		addChild(text);

		Container buttons = addChild(new Container());
		buttons.addChild(stay).addClickCommands(source -> onStay.run());
		buttons.addChild(new Button("Main menu"), 1).addClickCommands(source -> onLeave.run());
	}

	public void show(Ending ending) {
		rename(ending.title());
		text.setText(ending.text());
		stay.setText(ending.stay());
	}
}
