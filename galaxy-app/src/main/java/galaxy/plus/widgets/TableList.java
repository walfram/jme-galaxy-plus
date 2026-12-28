package galaxy.plus.widgets;

import com.simsilica.lemur.Container;
import com.simsilica.lemur.style.ElementId;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * A {@link ChoiceList} with several columns and their titles.
 */
public final class TableList<T> extends Container {
	private final ChoiceList<T> list;

	public TableList(List<TableColumn<T>> columns, Consumer<T> onChoose) {
		TableRow<T> titles = new TableRow<>(columns, new ElementId("list.titles"), new ElementId("list.title.cell"));
		titles.showTitles();
		addChild(titles);
		list = addChild(new ChoiceList<>(new TableRenderer<>(columns), onChoose));
	}

	/**
	 * @param marked where the marked one is, counted from 0
	 */
	public void show(List<T> lines, Optional<Integer> marked) {
		list.show(lines, marked);
	}
}
