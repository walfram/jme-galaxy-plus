package galaxy.plus.widgets.map;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.TextField;
import com.simsilica.lemur.event.ConsumingMouseListener;
import com.simsilica.lemur.style.ElementId;
import galaxy.Science;
import galaxy.Tech;
import galaxy.plus.snapshot.ScienceRow;
import galaxy.plus.snapshot.TechName;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.plus.widgets.NumberField;
import galaxy.plus.widgets.TableColumn;
import galaxy.plus.widgets.TableList;
import galaxy.plus.widgets.Window;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The sciences of the player with the share of each tech, one of them chosen. Below is the form for a new one, which
 * can start as a copy of the chosen one.
 */
public final class ScienceWidget extends Window {
	private static final float NOTE_WIDTH = 440f;
	private static final float NAME_WIDTH = 150f;

	private final TableList<ScienceRow> table;
	private final Button copy = new Button("Copy");
	private final Button remove = new Button("Remove");
	private final TextField name = new TextField("");
	private final Map<Tech, NumberField> shares = new EnumMap<>(Tech.class);
	private final Button create = new Button("Create");
	private final Label message = new Label("");

	private List<ScienceRow> sciences = List.of();
	private Optional<String> marked = Optional.empty();
	private boolean canDecide;

	public ScienceWidget(Consumer<ScienceDraft> onCreate, Consumer<Science> onRemove, Runnable onClose) {
		super("Sciences");
		// clicks beside the lines are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);
		table = addChild(new TableList<>(columns(), science -> mark(science.name())));
		Container chosenOne = addChild(new Container());
		chosenOne.addChild(copy).addClickCommands(source -> chosen().ifPresent(row -> show(new ScienceDraft(row.science()))));
		chosenOne.addChild(remove, 1).addClickCommands(source -> chosen().ifPresent(row -> onRemove.accept(row.science())));

		addNote("A science is a mix of techs that a planet researches together. Only the proportions count: 2 and 1 is the same as 4 and 2.");
		addForm();
		message.setMaxWidth(NOTE_WIDTH);
		addChild(message);
		Container buttons = addChild(new Container());
		buttons.addChild(create).addClickCommands(source -> onCreate.accept(draft()));
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
		show(new ScienceDraft());
	}

	private List<TableColumn<ScienceRow>> columns() {
		List<TableColumn<ScienceRow>> columns = new ArrayList<>();
		columns.add(new TableColumn<>("Science", 160f, HAlignment.Left, ScienceRow::name));
		for (Tech tech : Tech.values()) {
			columns.add(new TableColumn<>(new TechName(tech).text(), 70f, HAlignment.Right, science -> science.share(tech)));
		}
		columns.add(new TableColumn<>("Planets", 65f, HAlignment.Right, science -> String.valueOf(science.planets())));
		return columns;
	}

	private void addNote(String text) {
		addChild(new Label(text, new ElementId("dim.label"))).setMaxWidth(NOTE_WIDTH);
	}

	private void addForm() {
		Container form = addChild(new Container());
		name.setSingleLine(true);
		name.setPreferredWidth(NAME_WIDTH);
		form.addChild(new Label("New science"));
		form.addChild(name, 1);
		for (Tech tech : Tech.values()) {
			NumberField field = new NumberField("", () -> change(tech, -1), () -> change(tech, 1));
			shares.put(tech, field);
			form.addChild(new Label(new TechName(tech).text()));
			form.addChild(field, 1);
		}
	}

	/**
	 * What the player has typed for a new science stays. The chosen one stays chosen if it is still there, otherwise it
	 * is the first one.
	 *
	 * @param canGiveOrders whether the player can still create and remove sciences
	 */
	public void show(List<ScienceRow> next, boolean canGiveOrders) {
		sciences = List.copyOf(next);
		canDecide = canGiveOrders;
		tell("");
		refresh();
	}

	/**
	 * Chooses the science with this name, and empties the form for the next one.
	 */
	public void finish(String created) {
		show(new ScienceDraft());
		mark(created);
	}

	/**
	 * Why the last thing the player wanted isn't possible.
	 */
	public void tell(String text) {
		message.setText(text);
	}

	private void show(ScienceDraft draft) {
		name.setText(draft.name());
		shares.forEach((tech, field) -> field.show(draft.text(tech)));
	}

	private ScienceDraft draft() {
		ScienceDraft draft = new ScienceDraft().named(name.getText());
		for (Map.Entry<Tech, NumberField> share : shares.entrySet()) {
			draft = draft.with(share.getKey(), share.getValue().text());
		}
		return draft;
	}

	private void change(Tech tech, int by) {
		shares.get(tech).show(draft().changed(tech, by).text(tech));
	}

	private void mark(String science) {
		marked = Optional.of(science);
		refresh();
	}

	private Optional<ScienceRow> chosen() {
		return sciences.stream().filter(science -> marked.filter(science.name()::equals).isPresent()).findFirst()
				.or(() -> sciences.stream().findFirst());
	}

	private void refresh() {
		table.show(sciences, chosen().map(sciences::indexOf));
		copy.setEnabled(chosen().isPresent());
		remove.setEnabled(canDecide && chosen().filter(ScienceRow::canBeRemoved).isPresent());
		create.setEnabled(canDecide);
	}
}
