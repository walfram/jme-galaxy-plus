package galaxy.plus.widgets.map;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.PlanetRow;
import galaxy.plus.widgets.TableColumn;
import galaxy.plus.widgets.TableList;
import galaxy.plus.widgets.Window;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The planets of the player, or all of them, with what they make. A click on one chooses it.
 */
public final class PlanetListWidget extends Window {
	private final TableList<PlanetRow> table;
	private final Checkbox all = new Checkbox("Planets of others too");

	private List<PlanetRow> planets = List.of();
	private Optional<PlanetId> marked = Optional.empty();

	public PlanetListWidget(Consumer<PlanetId> onChoose, Runnable onClose) {
		super("Planets");
		// clicks beside the lines are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = addChild(new TableList<>(List.of(
				new TableColumn<>("Planet", 130f, HAlignment.Left, PlanetRow::name),
				new TableColumn<>("Owner", 60f, HAlignment.Left, PlanetRow::owner),
				new TableColumn<>("Size", 60f, HAlignment.Right, PlanetRow::size),
				new TableColumn<>("Population", 80f, HAlignment.Right, PlanetRow::population),
				new TableColumn<>("Industry", 65f, HAlignment.Right, PlanetRow::industry),
				new TableColumn<>("   Next turn", 190f, HAlignment.Left, planet -> "   " + planet.output())
		), planet -> onChoose.accept(planet.id())));

		Container buttons = addChild(new Container());
		buttons.addChild(all).addClickCommands(source -> refresh());
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
	}

	public void show(List<PlanetRow> next) {
		planets = List.copyOf(next);
		refresh();
	}

	/**
	 * Marks the planet the player looks at, if the list shows it.
	 */
	public void mark(Optional<PlanetId> planet) {
		marked = planet;
		refresh();
	}

	private void refresh() {
		List<PlanetRow> shown = planets.stream().filter(planet -> all.isChecked() || planet.isOwn()).toList();
		List<PlanetId> ids = shown.stream().map(PlanetRow::id).toList();
		table.show(shown, marked.filter(ids::contains).map(ids::indexOf));
		rename("Planets: %d".formatted(shown.size()));
	}
}
