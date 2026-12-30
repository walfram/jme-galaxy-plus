package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.game.command.Views;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.map.TargetWidget;

import java.util.Optional;
import java.util.function.Function;

/**
 * The player chooses on the map where to send ships, or where a cargo route goes. It tells about the planet under the mouse
 * whether it can be reached, and a click on it gives the order.
 */
public final class TargetState extends BaseAppState implements MapClicks {
	private final Node widgets = new Node("target-widgets");
	private final Views views;
	private Optional<TargetWidget> widget = Optional.empty();
	private Optional<Mission> mission = Optional.empty();
	private Function<PlanetId, Optional<String>> order = planet -> Optional.empty();
	private Optional<PlanetId> pointed = Optional.empty();

	public TargetState(Views views) {
		this.views = views;
	}

	/**
	 * Call it before enabling this state.
	 *
	 * @param onChoose gives the order for the planet that was clicked, and says why the game refused it, if it did
	 */
	public void show(Mission next, Function<PlanetId, Optional<String>> onChoose) {
		order = onChoose;
		mission = Optional.of(next);
		pointed = Optional.empty();
		widget.ifPresent(panel -> panel.show(next.title(), next.question()));
	}

	@Override
	public void update(float tpf) {
		Optional<PlanetId> now = getState(StrategicViewState.class).pickedPlanet().map(PlanetSnapshot::id);
		// only when it changes, so that a refusal stays readable
		if (!now.equals(pointed)) {
			pointed = now;
			mission.ifPresent(errand -> tell(now.map(id -> errand.target(id).text()).orElse(errand.question())));
		}
	}

	private void tell(String text) {
		widget.ifPresent(panel -> panel.tell(text));
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		planet.map(PlanetSnapshot::id).flatMap(order).ifPresent(this::tell);
	}

	@Override
	public void back() {
		mission.map(Mission::origin).ifPresent(views::showPlanet);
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
