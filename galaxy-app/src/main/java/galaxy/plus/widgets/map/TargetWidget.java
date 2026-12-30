package galaxy.plus.widgets.map;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.widgets.Window;

/**
 * Asks where ships are to go, while the player looks for a planet on the map.
 */
public final class TargetWidget extends Window {
	private static final float WIDTH = 270f;
	// three lines
	private static final float MESSAGE_HEIGHT = 72f;

	private final Label message = new Label("");

	public TargetWidget(Runnable onCancel) {
		super("Send ships");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		message.setMaxWidth(WIDTH);
		// the same for every text, or the button would jump
		message.setPreferredSize(new Vector3f(WIDTH, MESSAGE_HEIGHT, 0f));
		addChild(message);
		addChild(new Button("Cancel")).addClickCommands(source -> onCancel.run());
	}

	public void show(String title, String text) {
		rename(title);
		tell(text);
	}

	public void tell(String text) {
		message.setText(text);
	}
}
