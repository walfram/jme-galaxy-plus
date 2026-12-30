package galaxy.plus.widgets.design;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.widgets.ChoiceList;
import galaxy.plus.widgets.Window;

import java.util.List;
import java.util.Optional;

/**
 * The ship designs of the player, one of them chosen.
 */
public final class DesignListWidget extends Window {
	private static final float WIDTH = 270f;

	private final ChoiceList<ShipDesign> list;
	private final Label none = new Label("No ship designs yet", new ElementId("dim.label"));
	private final Container content = new Container();
	private final Container buttons = new Container();
	private final Button remove = new Button("Remove");
	private final Label message = new Label("");

	private List<ShipDesign> shown = List.of();

	public DesignListWidget(DesignActions player, Runnable onBack) {
		super("Ship designs");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		message.setMaxWidth(WIDTH);
		list = new ChoiceList<>(ShipDesign::text, design -> {
			allowRemoving();
			player.choose(design);
		});
		buttons.addChild(new Button("Copy...")).addClickCommands(source -> chosen().ifPresent(player::copy));
		buttons.addChild(remove, 1).addClickCommands(source -> chosen().ifPresent(player::remove));
		addChild(content);
		addChild(new Button("Back to map")).addClickCommands(source -> onBack.run());
	}

	/**
	 * The chosen design stays chosen if it is still there. Otherwise it is the first one.
	 */
	public void show(List<ShipDesign> designs) {
		Optional<String> before = chosen().map(design -> design.type().name());
		shown = List.copyOf(designs);
		mark(before);

		content.clearChildren();
		if (designs.isEmpty()) {
			content.addChild(none);
		} else {
			content.addChild(list);
			content.addChild(buttons);
		}
	}

	/**
	 * Chooses the design with this name, or the first one if there is none.
	 */
	public void mark(Optional<String> name) {
		List<String> names = shown.stream().map(design -> design.type().name()).toList();
		list.show(shown, name.filter(names::contains).or(() -> names.stream().findFirst()).map(names::indexOf));
		allowRemoving();
	}

	public Optional<ShipDesign> chosen() {
		return list.chosen();
	}

	public void tell(String text) {
		message.setText(text);
		content.addChild(message);
	}

	private void allowRemoving() {
		remove.setEnabled(chosen().filter(ShipDesign::canBeRemoved).isPresent());
	}
}
