package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.PlanetInfoWidget;
import galaxy.plus.widgets.TopRightControl;

/**
 * The widgets over the map. There are none until the player asks for one.
 */
public final class StrategicUiState extends BaseAppState {
	private final Node widgets = new Node("strategic-widgets");

	public void showPlanet(PlanetSnapshot planet) {
		widgets.detachAllChildren();
		PlanetInfoWidget info = new PlanetInfoWidget(new PlanetFacts(planet), this::closePlanet);
		info.addControl(new TopRightControl(getApplication().getCamera()));
		widgets.attachChild(info);
		getState(StrategicViewState.class).mark(planet.id());
	}

	public void closePlanet() {
		widgets.detachAllChildren();
		getState(StrategicViewState.class).unmark();
	}

	public boolean isShowingPlanet() {
		return !widgets.getChildren().isEmpty();
	}

	@Override
	protected void initialize(Application app) {
		// widgets are built when they are needed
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
