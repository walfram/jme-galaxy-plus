package galaxy.plus.widgets;

import com.simsilica.lemur.ListBox;
import com.simsilica.lemur.component.BorderLayout;
import com.simsilica.lemur.core.GuiControl;
import com.simsilica.lemur.core.VersionedList;
import com.simsilica.lemur.list.CellRenderer;
import com.simsilica.lemur.list.DefaultCellRenderer;
import com.simsilica.lemur.style.ElementId;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Lines of which one is marked. The player clicks on another one to choose it, and scrolls when there are many.
 */
public final class ChoiceList<T> extends ListBox<T> {
	private static final int MOST_LINES = 10;

	public ChoiceList(Function<T, String> toText, Consumer<T> onChoose) {
		this(new DefaultCellRenderer<>(new ElementId("list.item"), null, toText::apply), onChoose);
	}

	/**
	 * @param lines makes them, if they are more than a text
	 */
	// Lemur takes the commands as a generic array
	@SuppressWarnings("unchecked")
	public ChoiceList(CellRenderer<T> lines, Consumer<T> onChoose) {
		super(new VersionedList<>(), lines, null);
		addClickCommands(source -> chosen().ifPresent(onChoose));
	}

	public Optional<T> chosen() {
		return Optional.ofNullable(getSelectedItem());
	}

	/**
	 * @param marked where the marked one is, counted from 0
	 */
	public void show(List<T> choices, Optional<Integer> marked) {
		// the same list with new content, so that it stays scrolled to where it is
		getModel().clear();
		getModel().addAll(choices);
		int lines = Math.clamp(choices.size(), 1, MOST_LINES);
		if (lines != getVisibleItems()) {
			setVisibleItems(lines);
		}
		showSlider(choices.size() > MOST_LINES);
		getSelectionModel().clear();
		marked.ifPresent(getSelectionModel()::setSelection);
	}

	/**
	 * The slider is higher than a few lines, so it would stretch them.
	 */
	private void showSlider(boolean isNeeded) {
		BorderLayout layout = getControl(GuiControl.class).getLayout();
		boolean isShown = layout.getChildren().contains(getSlider());
		if (isNeeded && !isShown) {
			layout.addChild(BorderLayout.Position.East, getSlider());
		} else if (!isNeeded && isShown) {
			layout.removeChild(getSlider());
		}
	}
}
