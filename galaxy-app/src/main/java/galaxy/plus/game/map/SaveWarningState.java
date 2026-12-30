package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.plus.saving.SaveFailure;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.CentredControl;
import galaxy.plus.widgets.MessageWidget;

import java.util.Optional;

/**
 * Tells the player over the map that their game couldn't be saved. They can play on, or leave and lose something.
 * Escape closes the message before anything else on the map.
 */
public final class SaveWarningState extends BaseAppState implements MapClicks {
	// also in front of the message that the game has ended
	private static final float FRONT = 20f;

	private final Node widgets = new Node("save-warning-widgets");
	private final MapClicks map;
	private final Runnable onLeave;
	private Optional<MessageWidget> widget = Optional.empty();

	/**
	 * @param map     gets the clicks and keys that aren't for the message
	 * @param onLeave goes back to the main menu without saving
	 */
	public SaveWarningState(MapClicks map, Runnable onLeave) {
		this.map = map;
		this.onLeave = onLeave;
		widgets.setLocalTranslation(0f, 0f, FRONT);
	}

	/**
	 * Shows the message, or removes an older one if the game could be saved.
	 */
	public void show(Optional<SaveFailure> failure) {
		failure.ifPresentOrElse(news -> widget.ifPresent(panel -> {
			panel.show("The game isn't saved", news.text(), "Play on");
			widgets.attachChild(panel);
		}), this::close);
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
		MessageWidget panel = new MessageWidget("Leave anyway", this::close, onLeave);
		panel.addControl(new CentredControl(app.getCamera()));
		widget = Optional.of(panel);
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
