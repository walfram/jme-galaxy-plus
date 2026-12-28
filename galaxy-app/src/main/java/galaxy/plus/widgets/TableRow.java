package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Axis;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.FillMode;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.component.SpringGridLayout;
import com.simsilica.lemur.style.ElementId;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * One line of a {@link TableList}, or the titles above it.
 */
final class TableRow<T> extends Container {
	private final List<TableColumn<T>> columns;
	private final List<Label> cells = new ArrayList<>();

	TableRow(List<TableColumn<T>> columns, ElementId row, ElementId cell) {
		super(new SpringGridLayout(Axis.X, Axis.Y, FillMode.Last, FillMode.Even), row);
		this.columns = columns;
		for (TableColumn<T> column : columns) {
			Label label = addChild(new Label("", cell));
			label.setTextHAlignment(column.alignment());
			cells.add(label);
		}
	}

	void show(T line) {
		fill(column -> column.text().apply(line));
	}

	void showTitles() {
		fill(TableColumn::title);
	}

	private void fill(Function<TableColumn<T>, String> text) {
		for (int i = 0; i < cells.size(); i++) {
			Label cell = cells.get(i);
			cell.setText(text.apply(columns.get(i)));
			// forgets the size it had with the text before
			cell.setPreferredSize(null);
			cell.setPreferredSize(new Vector3f(columns.get(i).width(), cell.getPreferredSize().y, 0f));
		}
	}
}
