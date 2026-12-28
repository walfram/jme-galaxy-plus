package galaxy.plus.widgets;

import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.style.ElementId;

/**
 * A number the player can type, or change with the buttons beside it. It holds whatever was typed.
 */
public final class NumberField extends Container {
	private static final float WIDTH = 80f;
	// clicks again and again while it is held
	private static final ElementId STEP_BUTTON = new ElementId("spinner.button");

	private final TextField field;

	public NumberField(String text, Runnable onLess, Runnable onMore) {
		super(new SpringGridLayout(Axis.X, Axis.Y, FillMode.None, FillMode.Even));
		addChild(new Button("-", STEP_BUTTON)).addClickCommands(source -> onLess.run());
		field = addChild(new TextField(text));
		field.setSingleLine(true);
		field.setPreferredWidth(WIDTH);
		addChild(new Button("+", STEP_BUTTON)).addClickCommands(source -> onMore.run());
	}

	public String text() {
		return field.getText();
	}

	public void show(String text) {
		field.setText(text);
	}
}
