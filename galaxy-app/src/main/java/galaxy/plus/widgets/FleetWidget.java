package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.snapshot.FleetFacts;
import galaxy.ship.ShipGroupId;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The fleet of the chosen ships. The player sends it, or takes ships out; ships in no fleet join one or start a new one.
 */
public final class FleetWidget extends Container {
	// of the buttons that join a fleet
	private static final int COLUMNS = 2;

	private final Label title = new Label("");
	private final Container actions = new Container();
	private final Button send = new Button("Send fleet...");
	private final Button leave = new Button("Take out");
	private final RenameWidget rename;
	private final RenameWidget start;
	private final Container others = new Container();
	private final Consumer<String> onJoin;

	private FleetFacts shown = new FleetFacts();
	private Optional<ShipGroupId> chosen = Optional.empty();

	/**
	 * @param player    gets the orders for the fleet
	 * @param withShips calls back with the chosen group and the number of its ships
	 */
	FleetWidget(FleetOrders player, Consumer<BiConsumer<ShipGroupId, Integer>> withShips) {
		addChild(title);
		actions.addChild(send).addClickCommands(source -> chosen.ifPresent(player::sendFleet));
		actions.addChild(leave, 1).addClickCommands(source -> withShips.accept(player::leaveFleet));
		actions.addChild(new Button("Break up"), 2).addClickCommands(source -> chosen.ifPresent(player::breakUpFleet));
		rename = new RenameWidget("Rename fleet", name -> chosen.ifPresent(group -> player.renameFleet(group, name)));
		start = new RenameWidget("New fleet", name -> withShips.accept((group, ships) -> player.startFleet(group, ships, name)));
		onJoin = name -> withShips.accept((group, ships) -> player.joinFleet(group, ships, name));
	}

	/**
	 * Keeps what the player has typed if nothing has changed, so it can be called in every frame.
	 *
	 * @param isCounted whether the number of ships makes sense
	 */
	void show(ShipGroupId group, FleetFacts facts, boolean isCounted) {
		if (chosen.filter(group::equals).isEmpty() || !facts.equals(shown)) {
			chosen = Optional.of(group);
			shown = facts;
			rebuild();
		}
		send.setEnabled(facts.canSend());
		leave.setEnabled(isCounted);
	}

	private void rebuild() {
		title.setText(shown.text());
		others.clearChildren();
		for (int i = 0; i < shown.others().size(); i++) {
			String name = shown.others().get(i);
			others.addChild(new Button("Join " + name), i / COLUMNS, i % COLUMNS).addClickCommands(source -> onJoin.accept(name));
		}

		clearChildren();
		addChild(title);
		if (shown.name().isPresent()) {
			addChild(actions);
			addChild(rename);
		} else {
			addChild(start);
		}
		addChild(others);
		shown.name().ifPresent(name -> rename.show(name, true));
		start.offer(shown.freeName());
	}
}
