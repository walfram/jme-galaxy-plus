package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;

/**
 * Tells the player something important about their game. They can stay or leave the game.
 */
public final class MessageWidget extends Window {
	private static final float WIDTH = 360f;

	private final Label text = new Label("");
	private final Button stay = new Button("");

	/**
	 * @param leave the text of the button that leaves the game
	 */
	public MessageWidget(String leave, Runnable onStay, Runnable onLeave) {
		super("");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		text.setMaxWidth(WIDTH);
		addChild(text);

		Container buttons = addChild(new Container());
		buttons.addChild(stay).addClickCommands(source -> onStay.run());
		buttons.addChild(new Button(leave), 1).addClickCommands(source -> onLeave.run());
	}

	/**
	 * @param staying the text of the button that stays in the game
	 */
	public void show(String title, String message, String staying) {
		rename(title);
		text.setText(message);
		stay.setText(staying);
	}
}
