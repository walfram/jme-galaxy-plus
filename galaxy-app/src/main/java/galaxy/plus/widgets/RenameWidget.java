package galaxy.plus.widgets;

import com.jme3.input.KeyInput;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.event.KeyAction;
import galaxy.plus.snapshot.draft.TypedName;

import java.util.Optional;
import java.util.function.Consumer;

/**
 * A name the player can change, with the button or the Enter key. Below it is why the last try failed, if it did.
 */
public final class RenameWidget extends Container {
	private static final float FIELD_WIDTH = 170f;
	private static final float MESSAGE_WIDTH = 250f;

	private final TextField field = new TextField("");
	private final Button rename;
	private final Label message = new Label("");
	private final Consumer<String> onRename;

	// the name that needs no order, if there is one
	private Optional<String> current = Optional.empty();

	public RenameWidget(Consumer<String> onRename) {
		this("Rename", onRename);
	}

	/**
	 * @param action what the button says
	 */
	public RenameWidget(String action, Consumer<String> onRename) {
		this.rename = new Button(action);
		this.onRename = onRename;
		field.setSingleLine(true);
		field.setPreferredWidth(FIELD_WIDTH);
		field.getActionMap().put(new KeyAction(KeyInput.KEY_RETURN), (source, key) -> submit());
		field.getActionMap().put(new KeyAction(KeyInput.KEY_NUMPADENTER), (source, key) -> submit());
		message.setMaxWidth(MESSAGE_WIDTH);

		Container line = addChild(new Container());
		line.addChild(field);
		line.addChild(rename, 1).addClickCommands(source -> submit());
	}

	/**
	 * Forgets what the player has typed.
	 */
	public void show(String name, boolean canRename) {
		show(Optional.of(name), name, canRename);
	}

	/**
	 * Proposes a name for something new, which the player can take as it is.
	 */
	public void offer(String name) {
		show(Optional.empty(), name, true);
	}

	private void show(Optional<String> used, String name, boolean canRename) {
		current = used;
		field.setText(name);
		rename.setEnabled(canRename);
		message.removeFromParent();
	}

	public void tell(String text) {
		message.setText(text);
		addChild(message);
	}

	private void submit() {
		if (rename.isEnabled() && current.filter(new TypedName(field.getText()).value()::equals).isEmpty()) {
			onRename.accept(field.getText());
		}
	}
}
