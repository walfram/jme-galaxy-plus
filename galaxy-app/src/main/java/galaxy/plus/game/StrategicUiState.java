package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.PlanetInfoWidget;
import galaxy.plus.widgets.TopBarControl;
import galaxy.plus.widgets.TopMenuWidget;
import galaxy.plus.widgets.TopRightControl;

import java.util.Optional;

/**
 * The widgets over the map. Only the top menu is visible until the player asks for another one. A click on a planet shows
 * what is known about it, and a second click shows the planet from close up.
 */
public final class StrategicUiState extends BaseAppState implements MapClicks {
	private final Node widgets = new Node("strategic-widgets");
	private GalaxySnapshot galaxy;
	private Optional<TopMenuWidget> topMenu = Optional.empty();
	private Optional<PlanetInfoWidget> planetInfo = Optional.empty();
	private Optional<PlanetId> shown = Optional.empty();

	public StrategicUiState(GalaxySnapshot galaxy) {
		this.galaxy = galaxy;
	}

	/**
	 * Shows the galaxy as it is after a turn. The planet the player looks at stays open.
	 */
	public void show(GalaxySnapshot next) {
		galaxy = next;
		topMenu.ifPresent(menu -> menu.show(galaxy));
		shown.map(galaxy::planet).ifPresent(this::showPlanet);
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		planet.ifPresentOrElse(this::showPlanet, this::closePlanet);
		if (twice) {
			planet.map(PlanetSnapshot::id).ifPresent(getState(GameSessionState.class)::showPlanet);
		}
	}

	/**
	 * Closes what is open, or leaves the game.
	 */
	@Override
	public void back() {
		if (shown.isPresent()) {
			closePlanet();
		} else {
			getState(GameSessionState.class).leave();
		}
	}

	private void showPlanet(PlanetSnapshot planet) {
		shown = Optional.of(planet.id());
		planetInfo.ifPresent(info -> {
			info.show(new PlanetFacts(planet));
			widgets.attachChild(info);
		});
		getState(StrategicViewState.class).mark(planet.id());
	}

	private void closePlanet() {
		shown = Optional.empty();
		planetInfo.ifPresent(PlanetInfoWidget::removeFromParent);
		getState(StrategicViewState.class).unmark();
	}

	private void viewPlanet() {
		shown.ifPresent(getState(GameSessionState.class)::showPlanet);
	}

	@Override
	protected void initialize(Application app) {
		TopMenuWidget menu = new TopMenuWidget(app.getAssetManager(),
				() -> getState(GameSessionState.class).showShipDesign(),
				() -> getState(GameSessionState.class).showDesignList(),
				() -> getState(GameSessionState.class).endTurn());
		float menuHeight = menu.getPreferredSize().y;
		menu.addControl(new TopBarControl(app.getCamera()));
		widgets.attachChild(menu);
		topMenu = Optional.of(menu);

		PlanetInfoWidget info = new PlanetInfoWidget(this::viewPlanet, this::closePlanet);
		info.addControl(new TopRightControl(app.getCamera(), menuHeight));
		planetInfo = Optional.of(info);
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
