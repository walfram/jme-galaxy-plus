package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.ShipCount;
import galaxy.plus.snapshot.ShipGroupFacts;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.ShipGroupId;

import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The ship groups at a planet. The player chooses one of their own, and how many of its ships to send.
 */
public final class ShipGroupsWidget extends Window {
	private static final float WIDTH = 270f;

	private final ChoiceList<ShipGroupSnapshot> list = new ChoiceList<>(ShipGroupSnapshot::text, this::choose);
	private final Label none = new Label("No ships here", new ElementId("dim.label"));
	private final Container orders = new Container();
	private final NumberField count = new NumberField("", () -> change(-1), () -> change(1));
	private final Button send = new Button("Send...");
	private final Button stay = new Button("Let them stay");
	private final Label message = new Label("");

	private ShipGroupFacts facts = new ShipGroupFacts(List.of(), List.of());

	/**
	 * @param onSend gets the group, and how many of its ships are to go
	 * @param onStay gets the group that is not to leave after all
	 */
	public ShipGroupsWidget(BiConsumer<ShipGroupId, Integer> onSend, Consumer<ShipGroupId> onStay) {
		super("Ship groups");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		message.setMaxWidth(WIDTH);

		Container ships = orders.addChild(new Container());
		ships.addChild(new Label("Ships"));
		ships.addChild(count, 1);
		Container buttons = orders.addChild(new Container());
		buttons.addChild(send).addClickCommands(source -> chosen().ifPresent(group ->
				count(group).number().ifPresent(number -> onSend.accept(group.id(), number))));
		buttons.addChild(stay, 1).addClickCommands(source -> chosen().map(ShipGroupSnapshot::id).ifPresent(onStay));
	}

	/**
	 * The chosen group stays chosen if it is still there. Otherwise it is the first one that can be sent.
	 */
	public void show(ShipGroupFacts next) {
		Optional<ShipGroupSnapshot> before = list.chosen();
		facts = next;
		List<ShipGroupId> ids = facts.groups().stream().map(ShipGroupSnapshot::id).toList();
		Optional<Integer> marked = before.map(ShipGroupSnapshot::id).filter(ids::contains).map(ids::indexOf)
				.or(() -> facts.sendable().stream().findFirst().map(facts.groups()::indexOf));
		list.show(facts.groups(), marked);

		List.of(none, list, orders, message).forEach(this::removeChild);
		addChild(facts.groups().isEmpty() ? none : list);
		if (!facts.sendable().isEmpty()) {
			addChild(orders);
		}
		chosen().ifPresent(this::choose);
	}

	public void tell(String text) {
		message.setText(text);
		addChild(message);
	}

	/**
	 * Enables what can be done with the group and the number of ships that was typed.
	 */
	public void refresh() {
		send.setEnabled(chosen().filter(facts::canSend).flatMap(group -> count(group).number()).isPresent());
		stay.setEnabled(chosen().filter(facts::canSend).flatMap(ShipGroupSnapshot::journey).isPresent());
	}

	private Optional<ShipGroupSnapshot> chosen() {
		return list.chosen();
	}

	private void choose(ShipGroupSnapshot group) {
		count.show(new ShipCount(group.ships()).text());
		refresh();
	}

	private void change(int by) {
		chosen().ifPresent(group -> count.show(count(group).changed(by).text()));
	}

	private ShipCount count(ShipGroupSnapshot group) {
		return new ShipCount(count.text(), group.ships());
	}
}
