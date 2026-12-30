package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.planet.PlanetId;
import galaxy.plus.game.closeup.CloseUpCameraState;
import galaxy.plus.game.closeup.CloseUpInputState;
import galaxy.plus.game.closeup.DesignListState;
import galaxy.plus.game.closeup.PlanetViewState;
import galaxy.plus.game.closeup.ShipDesignState;
import galaxy.plus.game.command.DesignCommands;
import galaxy.plus.game.command.PlayerTurn;
import galaxy.plus.game.command.Views;
import galaxy.plus.game.map.InputManagementState;
import galaxy.plus.game.map.Message;
import galaxy.plus.game.map.MessageState;
import galaxy.plus.game.map.StrategicCameraState;
import galaxy.plus.game.map.StrategicUiState;
import galaxy.plus.game.map.StrategicViewState;
import galaxy.plus.game.map.TargetState;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFailure;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.ship.ShipGroupId;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it:
 * those of the map, of choosing a target there, of a single planet, of ship design and of the list of designs. It
 * switches between these views, of which only one is enabled at a time, ends the turn, and saves the game.
 */
public final class GameSessionState extends BaseAppState implements Views {
	private final PlayerTurn turn;
	private final Autosave autosave;
	private final Runnable onLeave;
	private final TurnRunner turns;
	private final StrategicViewState mapView;
	private final StrategicUiState mapUi;
	private final MessageState ending;
	private final MessageState saveWarning;
	private final TargetState target;
	private final PlanetViewState planetView;
	private final ShipDesignState shipDesign;
	private final DesignListState designList;
	private final List<AppState> mapStates;
	private final List<AppState> targetStates;
	private final List<AppState> planetStates;
	private final List<AppState> designStates;
	private final List<AppState> designListStates;
	private List<AppState> enabled = List.of();
	// not while a turn runs, because a turn that failed halfway leaves the game half changed
	private boolean saveOnClose = true;

	/**
	 * @param played   a new game, or one to continue
	 * @param autosave saves this game after every turn and when it is closed
	 * @param onLeave  is called when the player has left the game, but not when the program closes
	 */
	public GameSessionState(PlayedGame played, Autosave autosave, Runnable onLeave) {
		this.turn = new PlayerTurn(played);
		this.autosave = autosave;
		this.onLeave = onLeave;
		this.turns = new TurnRunner(new Opponents(played.races(), played.player()).players());
		GalaxySnapshot galaxy = turn.galaxy();
		this.mapView = new StrategicViewState(galaxy);
		this.mapUi = new StrategicUiState(galaxy, turn, this, this::endTurn, this::leave);
		this.ending = new MessageState(1, "Main menu", mapUi, this::leave);
		this.saveWarning = new MessageState(2, "Leave anyway", ending, this::leaveUnsaved);
		this.target = new TargetState(this);
		this.planetView = new PlanetViewState(turn, this);
		DesignCommands designs = new DesignCommands(turn);
		this.shipDesign = new ShipDesignState(designs, this);
		this.designList = new DesignListState(designs, this);
		// they are updated in this order, so the camera has moved before anything is drawn
		StrategicCameraState mapCamera = new StrategicCameraState(galaxy);
		this.mapStates = List.of(new InputManagementState(saveWarning), mapCamera, mapView, mapUi, ending, saveWarning);
		this.targetStates = List.of(new InputManagementState(target), mapCamera, mapView, target);
		CloseUpInputState closeUpInput = new CloseUpInputState(this);
		CloseUpCameraState closeUpCamera = new CloseUpCameraState();
		this.planetStates = List.of(closeUpInput, closeUpCamera, planetView);
		this.designStates = List.of(closeUpInput, closeUpCamera, shipDesign);
		this.designListStates = List.of(closeUpInput, closeUpCamera, designList);
		ending.showOnce(galaxy.ending().map(Message::new));
		enable(mapStates);
	}

	/**
	 * Lets the opponents give their orders, plays a turn, saves the game, and shows on the map what has become of the
	 * galaxy.
	 *
	 * @throws IllegalStateException if the game is over
	 */
	private void endTurn() {
		// keeps the player's orders if the turn fails
		turn.saveTo(autosave);
		saveOnClose = false;
		turns.play(turn.game());
		saveOnClose = true;
		turn.end();
		showMap();
		mapUi.show(turn.report());
		saveWarning.show(turn.saveTo(autosave).map(Message::new));
	}

	@Override
	public void showMap() {
		showMap(turn.galaxy());
	}

	/**
	 * @param galaxy as it is now; it takes a while to make on a large map, so an action makes only one
	 */
	private void showMap(GalaxySnapshot galaxy) {
		mapView.show(galaxy);
		mapUi.show(galaxy);
		ending.showOnce(galaxy.ending().map(Message::new));
		enable(mapStates);
	}

	@Override
	public void showPlanet(PlanetId id) {
		showPlanet(turn.galaxy(), id);
	}

	@Override
	public void showPlanet(PlanetId id, ShipGroupId marked) {
		GalaxySnapshot galaxy = turn.galaxy();
		showPlanet(galaxy, id);
		planetView.mark(galaxy, marked);
	}

	private void showPlanet(GalaxySnapshot galaxy, PlanetId id) {
		if (galaxy.planet(id).isIdentified()) {
			planetView.show(galaxy, id);
			enable(planetStates);
		} else {
			showMap(galaxy);
		}
	}

	@Override
	public void showShipDesign() {
		GalaxySnapshot galaxy = turn.galaxy();
		galaxy.techLevels().ifPresent(levels -> {
			shipDesign.show(galaxy, levels);
			enable(designStates);
		});
	}

	@Override
	public void showShipDesign(DesignDraft draft) {
		shipDesign.start(draft);
		showShipDesign();
	}

	@Override
	public void showDesignList() {
		GalaxySnapshot galaxy = turn.galaxy();
		galaxy.techLevels().ifPresent(levels -> {
			designList.show(galaxy, levels);
			enable(designListStates);
		});
	}

	@Override
	public void chooseTarget(Mission mission, Function<PlanetId, Optional<String>> onChoose) {
		mapView.show(turn.galaxy());
		mapView.showReach(mission.reachable());
		target.show(mission, onChoose);
		enable(targetStates);
	}

	/**
	 * Leaves the view alone that is enabled already, or its camera would start anew.
	 */
	private void enable(List<AppState> view) {
		if (view.equals(enabled)) {
			return;
		}
		enabled = view;
		states().forEach(state -> state.setEnabled(false));
		view.forEach(state -> state.setEnabled(true));
	}

	/**
	 * Those of all views, which share some.
	 */
	private List<AppState> states() {
		return Stream.of(mapStates, targetStates, planetStates, designStates, designListStates).flatMap(List::stream).distinct().toList();
	}

	/**
	 * Saves the game and goes back to the main menu. If it can't be saved, the player is asked first.
	 */
	private void leave() {
		Optional<SaveFailure> failure = turn.saveTo(autosave);
		saveWarning.show(failure.map(Message::new));
		if (failure.isEmpty()) {
			leaveUnsaved();
		}
	}

	/**
	 * Goes back to the main menu with the game as it was last saved.
	 */
	private void leaveUnsaved() {
		saveOnClose = false;
		getStateManager().detach(this);
		onLeave.run();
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
		// the player may have closed the window without leaving the game first
		if (saveOnClose) {
			turn.saveTo(autosave);
		}
	}
}
