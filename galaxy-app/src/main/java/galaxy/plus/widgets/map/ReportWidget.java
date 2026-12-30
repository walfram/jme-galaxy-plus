package galaxy.plus.widgets.map;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Checkbox;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.report.ReportLine;
import galaxy.plus.snapshot.report.TurnReport;
import galaxy.plus.widgets.TableColumn;
import galaxy.plus.widgets.TableList;
import galaxy.plus.widgets.Window;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * What happened in the last turn to the player, or to all races. A click on a line chooses the planet where it happened.
 */
public final class ReportWidget extends Window {
	private final TableList<ReportLine> table;
	private final Label none = new Label("Nothing to report", new ElementId("dim.label"));
	private final Container content = new Container();
	private final Checkbox all = new Checkbox("News of others too");

	private TurnReport report;

	public ReportWidget(TurnReport report, Consumer<PlanetId> onChoose, Runnable onClose) {
		super("");
		this.report = report;
		// clicks beside the lines are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = new TableList<>(List.of(
				new TableColumn<>("Planet", 130f, HAlignment.Left, ReportLine::place),
				new TableColumn<>("What happened", 440f, HAlignment.Left, ReportLine::text)
		), line -> line.planet().ifPresent(onChoose));
		addChild(content);

		Container buttons = addChild(new Container());
		buttons.addChild(all).addClickCommands(source -> refresh());
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
		refresh();
	}

	public void show(TurnReport next) {
		report = next;
		refresh();
	}

	/**
	 * Forgets which line the player has clicked on.
	 */
	public void unmark() {
		refresh();
	}

	private void refresh() {
		List<ReportLine> lines = report.lines().stream().filter(line -> all.isChecked() || line.concernsPlayer()).toList();
		content.clearChildren();
		content.addChild(lines.isEmpty() ? none : table);
		table.show(lines, Optional.empty());
		rename("Report of turn %d".formatted(report.turn()));
	}
}
