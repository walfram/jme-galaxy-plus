package galaxy.plus.widgets.design;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.plus.snapshot.draft.ShipPart;
import galaxy.plus.widgets.NumberField;
import galaxy.plus.widgets.Window;

import java.util.EnumMap;
import java.util.Map;

/**
 * The name and the parts of a new ship design.
 */
public final class ShipDesignWidget extends Window {
	private static final float LABEL_WIDTH = 100f;
	private static final float NAME_WIDTH = 150f;
	private static final float WIDTH = 270f;
	// two lines
	private static final float MESSAGE_HEIGHT = 48f;

	private final TextField name;
	private final Map<ShipPart, NumberField> parts = new EnumMap<>(ShipPart.class);
	private final Label message = new Label("");
	private final Button save = new Button("Save design");

	public ShipDesignWidget(DesignDraft start, Runnable onSave, Runnable onBack) {
		super("New ship design");
		addMouseListener(ConsumingMouseListener.INSTANCE);

		Container form = addChild(new Container());
		name = new TextField(start.name());
		name.setSingleLine(true);
		name.setPreferredWidth(NAME_WIDTH);
		addRow(form, "Name", name);
		for (ShipPart part : ShipPart.values()) {
			NumberField field = new NumberField(start.text(part), () -> change(part, -1), () -> change(part, 1));
			parts.put(part, field);
			addRow(form, part.label(), field);
		}

		message.setMaxWidth(WIDTH);
		message.setPreferredSize(new Vector3f(WIDTH, MESSAGE_HEIGHT, 0f));
		addChild(message);

		Container buttons = addChild(new Container());
		buttons.addChild(save).addClickCommands(source -> onSave.run());
		buttons.addChild(new Button("Back to map"), 1).addClickCommands(source -> onBack.run());
	}

	public void show(DesignDraft draft) {
		name.setText(draft.name());
		parts.forEach((part, field) -> field.show(draft.text(part)));
	}

	/**
	 * What the player has typed so far.
	 */
	public DesignDraft draft() {
		DesignDraft draft = new DesignDraft().named(name.getText());
		for (Map.Entry<ShipPart, NumberField> part : parts.entrySet()) {
			draft = draft.with(part.getKey(), part.getValue().text());
		}
		return draft;
	}

	/**
	 * @param canSave whether the design is good enough
	 */
	public void tell(String text, boolean canSave) {
		message.setText(text);
		save.setEnabled(canSave);
	}

	private void change(ShipPart part, int by) {
		parts.get(part).show(draft().changed(part, by).text(part));
	}

	private void addRow(Container form, String text, Panel value) {
		Label label = form.addChild(new Label(text));
		label.setPreferredSize(new Vector3f(LABEL_WIDTH, label.getPreferredSize().y, 0f));
		form.addChild(value, 1);
	}
}
