package galaxy.plus.widgets;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.PlanetFacts;

/**
 * What is known about the planet seen from close up, and the way back to the map.
 */
public final class PlanetWidget extends Window {
	private final FactsWidget lines;

	public PlanetWidget(Runnable onBack) {
		super("Planet");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = addChild(new FactsWidget());
		addChild(new Button("Back to map")).addClickCommands(source -> onBack.run());
	}

	public void show(PlanetFacts facts) {
		rename(facts.title());
		lines.show(facts.lines());
	}
}
