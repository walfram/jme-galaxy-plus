package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.planet.PlanetId;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.race.RaceId;
import galaxy.ship.ShipType;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it:
 * those of the map, of a single planet, and of ship design. Only one of these views is enabled at a time.
 */
public final class GameSessionState extends BaseAppState {
	private final GameContext game;
	private final RaceId player;
	private final TurnRunner turns = new TurnRunner();
	private final StrategicViewState mapView;
	private final StrategicUiState mapUi;
	private final List<AppState> mapStates;
	private final PlanetViewState planetView = new PlanetViewState();
	private final ShipDesignState shipDesign = new ShipDesignState();
	private final List<AppState> planetStates;
	private final List<AppState> designStates;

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
		CloseUpInputState closeUpInput = new CloseUpInputState();
		CloseUpCameraState closeUpCamera = new CloseUpCameraState();
		this.planetStates = List.of(closeUpInput, closeUpCamera, planetView);
		this.designStates = List.of(closeUpInput, closeUpCamera, shipDesign);
		enable(mapStates);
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
		enable(planetStates);
	}

	/**
	 * Goes from the map to ship design, if the player's race is still in the game.
	 */
	public void showShipDesign() {
		GalaxySnapshot galaxy = galaxy();
		galaxy.techLevels().ifPresent(levels -> {
			shipDesign.show(galaxy, levels);
			enable(designStates);
		});
	}

	/**
	 * Lets the player's planets build a new kind of ship.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> define(ShipType design) {
		try {
			game.give(new DefineShipType(race(), design));
			return Optional.empty();
		} catch (IllegalArgumentException | IllegalStateException refusal) {
			return Optional.of(refusal.getMessage());
		}
	}

	private Race race() {
		return game.races().playing().stream().filter(race -> race.raceId().equals(player)).findFirst()
				.orElseThrow(() -> new IllegalStateException("%s has left the game".formatted(player.value())));
	}

	/**
	 * Goes back to the map, which looks as the player left it.
	 */
	public void showMap() {
		enable(mapStates);
	}

	private void enable(List<AppState> view) {
		states().forEach(state -> state.setEnabled(false));
		view.forEach(state -> state.setEnabled(true));
	}

	/**
	 * Those of all views. The planet and ship design share some.
	 */
	private List<AppState> states() {
		return Stream.of(mapStates, planetStates, designStates).flatMap(List::stream).distinct().toList();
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
		stateManager.attachAll(states());
	}

	@Override
	public void stateDetached(AppStateManager stateManager) {
		states().forEach(stateManager::detach);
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
