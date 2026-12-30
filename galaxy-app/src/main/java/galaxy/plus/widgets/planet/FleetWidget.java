package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.snapshot.ships.FleetFacts;
import galaxy.plus.widgets.RenameWidget;
import galaxy.ship.ShipGroupId;

import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The fleet of the chosen ships. The player renames it or takes ships out; ships in no fleet join one or start a new one.
 */
public final class FleetWidget extends Container {
	// of the buttons that join a fleet
	private static final int COLUMNS = 2;

	private final Label title = new Label("");
	private final Container actions = new Container();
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
	 * @param onJoin    gets the name of another fleet
	 */
	FleetWidget(FleetOrders player, Consumer<BiConsumer<ShipGroupId, Integer>> withShips, Consumer<String> onJoin) {
		this.onJoin = onJoin;
		addChild(title);
		actions.addChild(leave).addClickCommands(source -> withShips.accept(player::leaveFleet));
		actions.addChild(new Button("Break up"), 1).addClickCommands(source -> chosen.ifPresent(player::breakUpFleet));
		rename = new RenameWidget("Rename fleet", name -> chosen.ifPresent(group -> player.renameFleet(group, name)));
		start = new RenameWidget("New fleet", name -> withShips.accept((group, ships) -> player.startFleet(group, ships, name)));
	}

	/**
	 * Keeps what the player has typed if nothing has changed, so it can be called in every frame.
	 *
	 * @param canLeave whether the player has chosen a number of ships that can be taken out
	 */
	void show(ShipGroupId group, FleetFacts facts, boolean canLeave) {
		if (chosen.filter(group::equals).isEmpty() || !facts.equals(shown)) {
			chosen = Optional.of(group);
			shown = facts;
			rebuild();
		}
		leave.setEnabled(canLeave);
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
