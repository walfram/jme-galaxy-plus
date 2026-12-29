package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.ShipGroupRow;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.ShipGroupId;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * All ship groups of the player, with where they are and where they go. A click on one chooses it, and
 * a button joins those with the same ships at the same place.
 */
public final class ShipGroupListWidget extends Window {
	private final TableList<ShipGroupRow> table;
	private final Label none = new Label("No ships", new ElementId("dim.label"));
	private final Container content = new Container();
	private final Button join = new Button("Join equal groups");

	private List<ShipGroupRow> groups = List.of();
	private Optional<ShipGroupId> marked = Optional.empty();

	public ShipGroupListWidget(Consumer<ShipGroupSnapshot> onChoose, Runnable onJoin, Runnable onClose) {
		super("Ship groups");
		// clicks beside the lines are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = new TableList<>(List.of(
				new TableColumn<>("Design", 130f, HAlignment.Left, ShipGroupRow::design),
				new TableColumn<>("Ships", 45f, HAlignment.Right, ShipGroupRow::ships),
				new TableColumn<>("   Cargo", 135f, HAlignment.Left, group -> "   " + group.cargo()),
				new TableColumn<>("Planet", 130f, HAlignment.Left, ShipGroupRow::place),
				new TableColumn<>("Goes to", 130f, HAlignment.Left, ShipGroupRow::destination),
				new TableColumn<>("Arrives in", 70f, HAlignment.Left, ShipGroupRow::arrival)
		), row -> onChoose.accept(row.group()));
		addChild(content);

		Container buttons = addChild(new Container());
		buttons.addChild(join).addClickCommands(source -> onJoin.run());
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
	}

	/**
	 * @param canJoin whether there are equal groups to join
	 */
	public void show(List<ShipGroupRow> next, boolean canJoin) {
		groups = List.copyOf(next);
		join.setEnabled(canJoin);
		content.clearChildren();
		content.addChild(groups.isEmpty() ? none : table);
		rename("Ship groups: %d".formatted(groups.size()));
		refresh();
	}

	/**
	 * Marks the group the player has chosen, if it is still there.
	 */
	public void mark(Optional<ShipGroupId> group) {
		marked = group;
		refresh();
	}

	private void refresh() {
		List<ShipGroupId> ids = groups.stream().map(ShipGroupRow::id).toList();
		table.show(groups, marked.filter(ids::contains).map(ids::indexOf));
	}
}
