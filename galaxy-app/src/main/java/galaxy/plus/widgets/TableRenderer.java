package galaxy.plus.widgets;

import com.simsilica.lemur.Panel;
import com.simsilica.lemur.list.CellRenderer;
import com.simsilica.lemur.style.ElementId;

import java.util.List;

/**
 * Makes the lines of a {@link TableList}, and uses them again when their content changes.
 */
final class TableRenderer<T> implements CellRenderer<T> {
	private final List<TableColumn<T>> columns;

	TableRenderer(List<TableColumn<T>> columns) {
		this.columns = columns;
	}

	@Override
	public void configureStyle(ElementId elementId, String style) {
		// all tables look the same
	}

	/**
	 * @param existing what this renderer has made for the place before, or {@code null}, as Lemur has it
	 */
	@Override
	@SuppressWarnings("unchecked")
	public Panel getView(T line, boolean selected, Panel existing) {
		TableRow<T> row = existing instanceof TableRow<?> made
				? (TableRow<T>) made
				: new TableRow<>(columns, new ElementId("list.row"), new ElementId("list.cell"));
		row.show(line);
		return row;
	}
}
