package galaxy.plus.widgets;

import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.ShipGroupFacts;

/**
 * The ship groups at a planet.
 */
public final class ShipGroupsWidget extends Window {
	private final FactsWidget lines;

	public ShipGroupsWidget() {
		super("Ship groups");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = addChild(new FactsWidget());
	}

	public void show(ShipGroupFacts facts) {
		lines.show(facts.lines());
	}
}
