package galaxy.plus.widgets.planet;

import com.simsilica.lemur.Button;
import com.simsilica.lemur.Container;
import com.simsilica.lemur.event.ConsumingMouseListener;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.widgets.FactsWidget;
import galaxy.plus.widgets.RenameWidget;
import galaxy.plus.widgets.Window;

import java.util.Optional;

/**
 * What is known about the planet seen from close up, a field to rename it if it is the player's, a
 * button to take back the last order, and the way back to the map.
 */
public final class PlanetWidget extends Window {
	private final FactsWidget lines;
	private final Container naming;
	private final RenameWidget name;
	private final Container undoing;
	private final Button undo = new Button("Undo");

	public PlanetWidget(PlanetOrders player) {
		super("Planet");
		addMouseListener(ConsumingMouseListener.INSTANCE);
		lines = addChild(new FactsWidget());
		naming = addChild(new Container());
		name = new RenameWidget(player::rename);
		undoing = addChild(new Container());
		undo.addClickCommands(source -> player.undo());
		addChild(new Button("Back to map")).addClickCommands(source -> player.leave());
	}

	/**
	 * @param canRename whether the planet takes the player's orders
	 */
	public void show(PlanetFacts facts, boolean canRename) {
		rename(facts.title());
		lines.show(facts.lines());
		name.show(facts.planet().name(), canRename);
		naming.clearChildren();
		if (canRename) {
			naming.addChild(name);
		}
	}

	/**
	 * @param last what the last order of this turn did, or empty if there is none to take back
	 */
	public void offerUndo(Optional<String> last) {
		undoing.clearChildren();
		last.ifPresent(what -> {
			undo.setText("Undo " + what);
			undoing.addChild(undo);
		});
	}

	public void tell(String text) {
		name.tell(text);
	}
}
