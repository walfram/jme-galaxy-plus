package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.PlanetFacts;

/**
 * What is known about a planet on the map.
 */
public final class PlanetInfoWidget extends Window {
	private final FactsWidget lines;

	public PlanetInfoWidget(Runnable onView, Runnable onClose) {
		super("Planet");
		// clicks beside the buttons are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);

		lines = addChild(new FactsWidget());

		Container buttons = addChild(new Container());
		buttons.addChild(new Button("View planet")).addClickCommands(source -> onView.run());
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
	}

	public void show(PlanetFacts facts) {
		rename(facts.title());
		lines.show(facts.lines());
	}
}
