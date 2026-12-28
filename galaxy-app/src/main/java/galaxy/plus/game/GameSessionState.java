package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.context.GameContext;
import galaxy.planet.PlanetId;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.race.RaceId;

import java.util.List;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it:
 * those of the map, and those of a single planet. Only one of these views is enabled at a time.
 */
public final class GameSessionState extends BaseAppState {
	private final GameContext game;
	private final RaceId player;
	private final TurnRunner turns = new TurnRunner();
	private final StrategicViewState mapView;
	private final StrategicUiState mapUi;
	private final List<AppState> mapStates;
	private final PlanetViewState planetView = new PlanetViewState();
	private final List<AppState> planetStates;

	public GameSessionState(GeneratedGame generated) {
		this(generated.start(), generated.player());
	}

	/**
	 * @param player the race of the person at the screen
	 */
	public GameSessionState(GameContext game, RaceId player) {
		this.game = game;
		this.player = player;
		GalaxySnapshot galaxy = galaxy();
		this.mapView = new StrategicViewState(galaxy);
		this.mapUi = new StrategicUiState(galaxy);
		// they are updated in this order, so the camera has moved before anything is drawn
		this.mapStates = List.of(new InputManagementState(), new StrategicCameraState(galaxy), mapView, mapUi);
		this.planetStates = List.of(new PlanetInputState(), new PlanetCameraState(), planetView);
		planetStates.forEach(state -> state.setEnabled(false));
	}

	/**
	 * What the player sees now.
	 */
	public GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game, player);
	}

	/**
	 * Plays a turn, and shows on the map what has become of the galaxy.
	 *
	 * @throws IllegalStateException if the game is over
	 */
	public void endTurn() {
		turns.play(game);
		GalaxySnapshot galaxy = galaxy();
		mapView.show(galaxy);
		mapUi.show(galaxy);
	}

	/**
	 * Goes from the map to a planet, as it is now.
	 */
	public void showPlanet(PlanetId id) {
		planetView.show(galaxy(), id);
		mapStates.forEach(state -> state.setEnabled(false));
		planetStates.forEach(state -> state.setEnabled(true));
	}

	/**
	 * Goes back to the map, which looks as the player left it.
	 */
	public void showMap() {
		planetStates.forEach(state -> state.setEnabled(false));
		mapStates.forEach(state -> state.setEnabled(true));
	}

	/**
	 * Ends the game and goes back to the main menu. The game is lost, because it can't be saved yet.
	 */
	public void leave() {
		getStateManager().detach(this);
		getState(MainMenuViewState.class).setEnabled(true);
	}

	@Override
	public void stateAttached(AppStateManager stateManager) {
		stateManager.attachAll(mapStates);
		stateManager.attachAll(planetStates);
	}

	@Override
	public void stateDetached(AppStateManager stateManager) {
		mapStates.forEach(stateManager::detach);
		planetStates.forEach(stateManager::detach);
	}

	@Override
	protected void initialize(Application app) {
		// the game is ready
	}

	@Override
	protected void onEnable() {
		// the views show themselves
	}

	@Override
	protected void onDisable() {
		// the views hide themselves
	}

	@Override
	protected void cleanup(Application app) {
		// nothing to release
	}
}
