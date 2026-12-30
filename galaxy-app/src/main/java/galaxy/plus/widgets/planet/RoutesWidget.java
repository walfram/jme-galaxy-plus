package galaxy.plus.widgets.planet;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.Panel;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.plus.snapshot.PlanetRoutes;
import galaxy.plus.widgets.Window;

/**
 * The cargo routes of a planet, with buttons to set and to end each of them.
 */
public final class RoutesWidget extends Window {
	private static final float FREIGHT_WIDTH = 90f;
	private static final float DESTINATION_WIDTH = 130f;
	private static final float NOTE_WIDTH = 310f;

	private final PlanetOrders player;
	private final Container table;
	private final Label note;

	public RoutesWidget(PlanetOrders player, Runnable onProduction) {
		super("Cargo routes");
		this.player = player;
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = addChild(new Container());
		note = addChild(new Label("", new ElementId("dim.label")));
		note.setMaxWidth(NOTE_WIDTH);
		addChild(new Button("Production...")).addClickCommands(source -> onProduction.run());
	}

	public void show(PlanetRoutes routes) {
		table.clearChildren();
		for (int row = 0; row < routes.lines().size(); row++) {
			addRow(routes.lines().get(row), row);
		}
		note.setText(routes.note());
	}

	private void addRow(PlanetRoutes.Line line, int row) {
		widen(table.addChild(new Label(line.freight().label()), row, 0), FREIGHT_WIDTH);
		widen(table.addChild(new Label(line.destination().map("to %s"::formatted).orElse("")), row, 1), DESTINATION_WIDTH);
		table.addChild(new Button("Set..."), row, 2).addClickCommands(source -> player.chooseRoute(line.freight()));
		Button end = table.addChild(new Button("End"), row, 3);
		end.setEnabled(line.destination().isPresent());
		end.addClickCommands(source -> player.endRoute(line.freight()));
	}

	/**
	 * Wider names make their column wider.
	 */
	private void widen(Panel cell, float width) {
		Vector3f needed = cell.getPreferredSize();
		cell.setPreferredSize(new Vector3f(Math.max(width, needed.x), needed.y, 0f));
	}
}
