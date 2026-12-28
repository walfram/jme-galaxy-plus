package galaxy.plus.widgets;

import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.snapshot.ShipFigures;

/**
 * The parts of a ship design, and below them how good such a ship would be.
 */
public final class DesignColumnWidget extends Container {
	private final Window design = new Window("");
	private final FactsWidget lines;
	private final ShipFiguresWidget figures;

	public DesignColumnWidget() {
		design.addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = design.addChild(new FactsWidget());
		addChild(design);
		figures = addChild(new ShipFiguresWidget());
	}

	public void show(ShipDesign shown, ShipFigures goodness) {
		design.rename(shown.type().name());
		lines.show(shown.lines());
		figures.show(goodness);
	}
}
