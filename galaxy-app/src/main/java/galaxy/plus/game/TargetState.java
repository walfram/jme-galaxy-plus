package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.TargetWidget;
import galaxy.plus.widgets.TopLeftControl;

import java.util.Optional;

/**
 * The player chooses on the map where to send ships. It tells how far the planet under the mouse is, and a click on it
 * gives the order.
 */
public final class TargetState extends BaseAppState implements MapClicks {
	private static final String QUESTION = "Click on the planet to send them to. Those with a green ring are within reach.";

	private final Node widgets = new Node("target-widgets");
	private Optional<TargetWidget> widget = Optional.empty();
	private Optional<Mission> mission = Optional.empty();
	private Optional<PlanetId> pointed = Optional.empty();

	/**
	 * Call it before enabling this state.
	 */
	public void show(Mission next) {
		mission = Optional.of(next);
		pointed = Optional.empty();
		widget.ifPresent(panel -> panel.show(next.title(), QUESTION));
	}

	@Override
	public void update(float tpf) {
		Optional<PlanetId> now = getState(StrategicViewState.class).pickedPlanet().map(PlanetSnapshot::id);
		// only when it changes, so that a refusal stays readable
		if (!now.equals(pointed)) {
			pointed = now;
			tell(now.flatMap(id -> mission.map(ships -> ships.target(id).text())).orElse(QUESTION));
		}
	}

	private void tell(String text) {
		widget.ifPresent(panel -> panel.tell(text));
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		planet.ifPresent(target -> mission.flatMap(ships ->
				getState(GameSessionState.class).send(ships.group(), ships.ships(), target.id())).ifPresent(this::tell));
	}

	@Override
	public void back() {
		mission.map(Mission::origin).ifPresent(getState(GameSessionState.class)::showPlanet);
	}

	@Override
	protected void initialize(Application app) {
		TargetWidget panel = new TargetWidget(this::back);
		panel.addControl(new TopLeftControl(app.getCamera()));
		widgets.attachChild(panel);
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
