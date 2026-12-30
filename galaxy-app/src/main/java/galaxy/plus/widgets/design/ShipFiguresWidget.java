package galaxy.plus.widgets.design;

import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.ShipFigures;
import galaxy.plus.widgets.FactsWidget;
import galaxy.plus.widgets.Window;

/**
 * How good a ship would be if it were built now.
 */
public final class ShipFiguresWidget extends Window {
	private final FactsWidget lines;

	public ShipFiguresWidget() {
		super("With your tech levels");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = addChild(new FactsWidget());
	}

	public void show(ShipFigures figures) {
		lines.show(figures.lines());
	}
}
