package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.PlanetInfoWidget;
import galaxy.plus.widgets.TopRightControl;

import java.util.Optional;

/**
 * The widgets over the map. None of them is visible until the player asks for it.
 */
public final class StrategicUiState extends BaseAppState {
	private final Node widgets = new Node("strategic-widgets");
	private Optional<PlanetInfoWidget> planetInfo = Optional.empty();
	private Optional<PlanetId> shown = Optional.empty();

	public void showPlanet(PlanetSnapshot planet) {
		shown = Optional.of(planet.id());
		planetInfo.ifPresent(info -> {
			info.show(new PlanetFacts(planet));
			widgets.attachChild(info);
		});
		getState(StrategicViewState.class).mark(planet.id());
	}

	public void closePlanet() {
		shown = Optional.empty();
		widgets.detachAllChildren();
		getState(StrategicViewState.class).unmark();
	}

	public boolean isShowingPlanet() {
		return shown.isPresent();
	}

	private void viewPlanet() {
		shown.ifPresent(getState(GameSessionState.class)::showPlanet);
	}

	@Override
	protected void initialize(Application app) {
		PlanetInfoWidget info = new PlanetInfoWidget(this::viewPlanet, this::closePlanet);
		info.addControl(new TopRightControl(app.getCamera()));
		planetInfo = Optional.of(info);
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
