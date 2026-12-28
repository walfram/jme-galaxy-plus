package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.widgets.MenuActions;
import galaxy.plus.widgets.PlanetInfoWidget;
import galaxy.plus.widgets.PlanetListWidget;
import galaxy.plus.widgets.TopBarControl;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopMenuWidget;
import galaxy.plus.widgets.TopRightControl;

import java.util.Optional;

/**
 * The widgets over the map. Only the top menu is visible until the player asks for another one. A click on a planet shows
 * what is known about it, and a second click shows the planet from close up. The planet list finds planets on the map.
 */
public final class StrategicUiState extends BaseAppState implements MapClicks, MenuActions {
	private final Node widgets = new Node("strategic-widgets");
	private GalaxySnapshot galaxy;
	private Optional<TopMenuWidget> topMenu = Optional.empty();
	private Optional<PlanetInfoWidget> planetInfo = Optional.empty();
	private Optional<PlanetListWidget> planetList = Optional.empty();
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
		planetList.ifPresent(list -> list.show(galaxy.planetRows()));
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
		} else if (isPlanetListOpen()) {
			closePlanetList();
		} else {
			getState(GameSessionState.class).leave();
		}
	}

	@Override
	public void switchPlanetList() {
		if (isPlanetListOpen()) {
			closePlanetList();
		} else {
			planetList.ifPresent(widgets::attachChild);
		}
	}

	@Override
	public void createShipDesign() {
		getState(GameSessionState.class).showShipDesign();
	}

	@Override
	public void showShipDesigns() {
		getState(GameSessionState.class).showDesignList();
	}

	@Override
	public void endTurn() {
		getState(GameSessionState.class).endTurn();
	}

	private boolean isPlanetListOpen() {
		return planetList.filter(widgets::hasChild).isPresent();
	}

	private void closePlanetList() {
		planetList.ifPresent(PlanetListWidget::removeFromParent);
	}

	private void findPlanet(PlanetId id) {
		PlanetSnapshot planet = galaxy.planet(id);
		getState(StrategicCameraState.class).lookAt(planet.coordinates());
		showPlanet(planet);
	}

	private void showPlanet(PlanetSnapshot planet) {
		shown = Optional.of(planet.id());
		planetInfo.ifPresent(info -> {
			info.show(new PlanetFacts(planet));
			widgets.attachChild(info);
		});
		planetList.ifPresent(list -> list.mark(shown));
		getState(StrategicViewState.class).mark(planet.id());
	}

	private void closePlanet() {
		shown = Optional.empty();
		planetInfo.ifPresent(PlanetInfoWidget::removeFromParent);
		planetList.ifPresent(list -> list.mark(shown));
		getState(StrategicViewState.class).unmark();
	}

	private void viewPlanet() {
		shown.ifPresent(getState(GameSessionState.class)::showPlanet);
	}

	@Override
	protected void initialize(Application app) {
		TopMenuWidget menu = new TopMenuWidget(app.getAssetManager(), this);
		float menuHeight = menu.getPreferredSize().y;
		menu.addControl(new TopBarControl(app.getCamera()));
		widgets.attachChild(menu);
		topMenu = Optional.of(menu);

		PlanetInfoWidget info = new PlanetInfoWidget(this::viewPlanet, this::closePlanet);
		info.addControl(new TopRightControl(app.getCamera(), menuHeight));
		planetInfo = Optional.of(info);

		PlanetListWidget list = new PlanetListWidget(this::findPlanet, this::closePlanetList);
		list.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		planetList = Optional.of(list);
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
