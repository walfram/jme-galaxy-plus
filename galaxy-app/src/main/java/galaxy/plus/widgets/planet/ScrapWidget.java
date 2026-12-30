package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.Label;
import galaxy.plus.snapshot.ships.Scrapping;

/**
 * Asks the player whether some ships are really to be taken apart.
 */
public final class ScrapWidget extends Container {
	private static final float WIDTH = 300f;

	private final Label question = new Label("");

	public ScrapWidget(Runnable onScrap, Runnable onKeep) {
		question.setMaxWidth(WIDTH);
		addChild(question);
		Container buttons = addChild(new Container());
		buttons.addChild(new Button("Scrap them")).addClickCommands(source -> onScrap.run());
		buttons.addChild(new Button("Keep them"), 1).addClickCommands(source -> onKeep.run());
	}

	public void show(Scrapping scrapping) {
		question.setText(scrapping.text());
	}
}
