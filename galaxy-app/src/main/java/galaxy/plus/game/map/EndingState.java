package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.plus.snapshot.Ending;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.CentredControl;
import galaxy.plus.widgets.MessageWidget;

import java.util.Optional;

/**
 * Tells the player over the map that they have won, lost, or are out of the game. Each of these is told once, also if
 * the player goes on to watch the others. Escape closes the message before anything else on the map.
 */
public final class EndingState extends BaseAppState implements MapClicks {
	// in front of the other panels on the map
	private static final float FRONT = 10f;

	private final Node widgets = new Node("ending-widgets");
	private final MapClicks map;
	private final Runnable onLeave;
	private GalaxySnapshot galaxy;
	private Optional<MessageWidget> widget = Optional.empty();
	private Optional<Ending> told = Optional.empty();

	/**
	 * @param map     gets the clicks and keys that aren't for the message
	 * @param onLeave goes back to the main menu
	 */
	public EndingState(GalaxySnapshot galaxy, MapClicks map, Runnable onLeave) {
		this.galaxy = galaxy;
		this.map = map;
		this.onLeave = onLeave;
		widgets.setLocalTranslation(0f, 0f, FRONT);
	}

	/**
	 * Shows the message if the game has ended for the player since the last time.
	 */
	public void show(GalaxySnapshot next) {
		galaxy = next;
		Optional<Ending> ending = galaxy.ending();
		if (!ending.equals(told)) {
			told = ending;
			ending.ifPresent(news -> widget.ifPresent(panel -> {
				panel.show(news.title(), news.text(), news.stay());
				widgets.attachChild(panel);
			}));
		}
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		map.click(planet, twice);
	}

	@Override
	public void back() {
		if (widget.filter(widgets::hasChild).isPresent()) {
			close();
		} else {
			map.back();
		}
	}

	private void close() {
		widget.ifPresent(MessageWidget::removeFromParent);
	}

	@Override
	protected void initialize(Application app) {
		MessageWidget panel = new MessageWidget("Main menu", this::close, onLeave);
		panel.addControl(new CentredControl(app.getCamera()));
		widget = Optional.of(panel);
		show(galaxy);
	}

	@Override
	protected void onEnable() {
		((SimpleApplication) getApplication()).getGuiNode().attachChild(widgets);
	}

	@Override
	protected void onDisable() {
		widgets.removeFromParent();
	}

	@Override
	protected void cleanup(Application app) {
		widgets.detachAllChildren();
	}
}
