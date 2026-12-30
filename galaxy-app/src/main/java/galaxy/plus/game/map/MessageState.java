package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.CentredControl;
import galaxy.plus.widgets.MessageWidget;

import java.util.Optional;

/**
 * Tells the player something important over the map, such as that they have won. They can stay in the game or leave it.
 * Escape closes the message before anything else on the map. It wraps the clicks of the map, or another state like
 * this one, whose message is then behind.
 */
public final class MessageState extends BaseAppState implements MapClicks {
	// so far in front of the panels on the map, or of the next layer
	private static final float LAYER_DEPTH = 10f;

	private final Node widgets = new Node("message-widgets");
	private final String leave;
	private final MapClicks behind;
	private final Runnable onLeave;
	private Optional<MessageWidget> widget = Optional.empty();
	private Optional<Message> latest = Optional.empty();

	/**
	 * @param layer   1 for the message right in front of the map, more for one in front of that
	 * @param leave   the text of the button that leaves the game
	 * @param behind  gets the clicks and keys that aren't for the message
	 * @param onLeave goes back to the main menu
	 */
	public MessageState(int layer, String leave, MapClicks behind, Runnable onLeave) {
		this.leave = leave;
		this.behind = behind;
		this.onLeave = onLeave;
		widgets.setLocalTranslation(0f, 0f, layer * LAYER_DEPTH);
	}

	/**
	 * Shows a message, or removes the one before if there is none now.
	 */
	public void show(Optional<Message> message) {
		latest = message;
		message.ifPresentOrElse(news -> widget.ifPresent(panel -> {
			panel.show(news.title(), news.text(), news.stay());
			widgets.attachChild(panel);
		}), this::close);
	}

	/**
	 * The same, but a message that was the latest one already isn't shown again after the player has closed it.
	 */
	public void showOnce(Optional<Message> message) {
		if (!message.equals(latest)) {
			show(message);
		}
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		behind.click(planet, twice);
	}

	@Override
	public void back() {
		if (widget.filter(widgets::hasChild).isPresent()) {
			close();
		} else {
			behind.back();
		}
	}

	private void close() {
		widget.ifPresent(MessageWidget::removeFromParent);
	}

	@Override
	protected void initialize(Application app) {
		MessageWidget panel = new MessageWidget(leave, this::close, onLeave);
		panel.addControl(new CentredControl(app.getCamera()));
		widget = Optional.of(panel);
		// one from before there was a panel
		show(latest);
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
