package galaxy.plus.widgets.design;

import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.snapshot.ShipFigures;
import galaxy.plus.widgets.FactsWidget;
import galaxy.plus.widgets.RenameWidget;
import galaxy.plus.widgets.Window;

import java.util.function.Consumer;

/**
 * The parts of a ship design with a field to rename it, and below them how good such a ship would be.
 */
public final class DesignColumnWidget extends Container {
	private final Window design = new Window("");
	private final FactsWidget lines;
	private final RenameWidget name;
	private final ShipFiguresWidget figures;

	public DesignColumnWidget(Consumer<String> onRename) {
		design.addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = design.addChild(new FactsWidget());
		name = design.addChild(new RenameWidget(onRename));
		addChild(design);
		figures = addChild(new ShipFiguresWidget());
	}

	public void show(ShipDesign shown, ShipFigures goodness) {
		design.rename(shown.type().name());
		lines.show(shown.lines());
		name.show(shown.type().name(), shown.canBeRenamed());
		figures.show(goodness);
	}

	/**
	 * Why the design can't have its new name.
	 */
	public void tell(String text) {
		name.tell(text);
	}
}
