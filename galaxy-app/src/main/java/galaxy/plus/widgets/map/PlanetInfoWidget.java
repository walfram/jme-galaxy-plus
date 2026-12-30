package galaxy.plus.widgets.map;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.widgets.FactsWidget;
import galaxy.plus.widgets.Window;

/**
 * What is known about a planet on the map. Only one that the player can see can be viewed from close up.
 */
public final class PlanetInfoWidget extends Window {
	private final FactsWidget lines;
	private final Button view;

	public PlanetInfoWidget(Runnable onView, Runnable onClose) {
		super("Planet");
		// clicks beside the buttons are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);

		lines = addChild(new FactsWidget());

		Container buttons = addChild(new Container());
		view = buttons.addChild(new Button("View planet"));
		view.addClickCommands(source -> onView.run());
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
	}

	public void show(PlanetFacts facts) {
		rename(facts.title());
		lines.show(facts.lines());
		view.setEnabled(facts.planet().isIdentified());
	}
}
