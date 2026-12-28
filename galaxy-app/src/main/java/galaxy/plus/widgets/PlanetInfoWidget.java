package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.PlanetFacts;

/**
 * What is known about a planet. There is no planet view yet, so its button is disabled.
 */
public final class PlanetInfoWidget extends Window {
	private static final float WIDTH = 260f;

	public PlanetInfoWidget(PlanetFacts facts, Runnable onClose) {
		super(facts.title());
		// clicks beside the buttons are not meant for the map behind
		addMouseListener(ConsumingMouseListener.INSTANCE);

		FactsWidget lines = addChild(new FactsWidget(facts.lines()));
		lines.setPreferredSize(new Vector3f(WIDTH, lines.getPreferredSize().y, 0f));

		Container buttons = addChild(new Container());
		buttons.addChild(new Button("View planet")).setEnabled(false);
		buttons.addChild(new Button("Close"), 1).addClickCommands(source -> onClose.run());
	}
}
