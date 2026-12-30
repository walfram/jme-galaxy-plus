package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.Product;
import galaxy.Science;
import galaxy.planet.PlanetId;
import galaxy.plus.game.command.DesignCommands;
import galaxy.plus.game.command.FleetCommands;
import galaxy.plus.game.command.PlanetCommands;
import galaxy.plus.game.command.PlayerTurn;
import galaxy.plus.game.command.RaceCommands;
import galaxy.plus.game.command.ShipCommands;
import galaxy.plus.game.command.ShipOutcome;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFailure;
import galaxy.plus.snapshot.Freight;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it:
 * those of the map, of choosing a target there, of a single planet, of ship design and of the list of designs. Only one of these views is enabled at a time.
 */
public final class GameSessionState extends BaseAppState {
	private final PlayerTurn turn;
	private final ShipCommands ships;
	private final FleetCommands fleets;
	private final PlanetCommands planets;
	private final DesignCommands designs;
	private final RaceCommands race;
	private final Autosave autosave;
	private final Runnable onLeave;
	private final TurnRunner turns;
	private final StrategicViewState mapView;
	private final StrategicUiState mapUi;
	private final EndingState ending;
	private final SaveWarningState saveWarning;
	private final List<AppState> mapStates;
	private final PlanetViewState planetView;
	private final ShipDesignState shipDesign = new ShipDesignState();
	private final DesignListState designList = new DesignListState();
	private final TargetState target = new TargetState();
	private final List<AppState> targetStates;
	private final List<AppState> planetStates;
	private final List<AppState> designStates;
	private final List<AppState> designListStates;
	// not while a turn runs, because a turn that failed halfway leaves the game half changed
	private boolean saveOnClose = true;

	/**
	 * @param played   a new game, or one to continue
	 * @param autosave saves this game after every turn and when it is closed
	 * @param onLeave  is called when the player has left the game, but not when the program closes
	 */
	public GameSessionState(PlayedGame played, Autosave autosave, Runnable onLeave) {
		this.turn = new PlayerTurn(played);
		this.ships = new ShipCommands(turn);
		this.fleets = new FleetCommands(turn);
		this.planets = new PlanetCommands(turn);
		this.designs = new DesignCommands(turn);
		this.race = new RaceCommands(turn);
		this.planetView = new PlanetViewState(ships, fleets);
		this.autosave = autosave;
		this.onLeave = onLeave;
		this.turns = new TurnRunner(new Opponents(played.races(), played.player()).players());
		GalaxySnapshot galaxy = galaxy();
		this.mapView = new StrategicViewState(galaxy);
		this.mapUi = new StrategicUiState(galaxy, played.report());
		this.ending = new EndingState(galaxy, mapUi);
		this.saveWarning = new SaveWarningState(ending);
		// they are updated in this order, so the camera has moved before anything is drawn
		StrategicCameraState mapCamera = new StrategicCameraState(galaxy);
		this.mapStates = List.of(new InputManagementState(saveWarning), mapCamera, mapView, mapUi, ending, saveWarning);
		this.targetStates = List.of(new InputManagementState(target), mapCamera, mapView, target);
		CloseUpInputState closeUpInput = new CloseUpInputState();
		CloseUpCameraState closeUpCamera = new CloseUpCameraState();
		this.planetStates = List.of(closeUpInput, closeUpCamera, planetView);
		this.designStates = List.of(closeUpInput, closeUpCamera, shipDesign);
		this.designListStates = List.of(closeUpInput, closeUpCamera, designList);
		enable(mapStates);
	}

	/**
	 * What the player sees now.
	 */
	public GalaxySnapshot galaxy() {
		return turn.galaxy();
	}

	/**
	 * Lets the opponents give their orders, plays a turn, saves the game, and shows on the map what has become of the
	 * galaxy.
	 *
	 * @throws IllegalStateException if the game is over
	 */
	public void endTurn() {
		// keeps the player's orders if the turn fails
		turn.saveTo(autosave);
		saveOnClose = false;
		turns.play(turn.game());
		saveOnClose = true;
		turn.end();
		refreshMap();
		mapUi.show(turn.report());
		saveWarning.show(turn.saveTo(autosave));
	}

	private void refreshMap() {
		refreshMap(galaxy());
	}

	private void refreshMap(GalaxySnapshot galaxy) {
		mapView.show(galaxy);
		mapUi.show(galaxy);
		mapUi.offerUndo(turn.lastOrder());
		ending.show(galaxy);
	}

	private void refreshPlanet(PlanetId id) {
		refreshPlanet(galaxy(), id);
	}

	/**
	 * Goes back to the map if the player can no longer see the planet, because their last ships there are gone.
	 *
	 * @param galaxy as it is now; it takes a while to make on a large map, so an action makes only one
	 */
	private void refreshPlanet(GalaxySnapshot galaxy, PlanetId id) {
		if (!galaxy.planet(id).isIdentified()) {
			showMap(galaxy);
			return;
		}
		planetView.show(galaxy, id, planets.choices(galaxy, id));
		planetView.offerUndo(turn.lastOrder());
	}

	/**
	 * Takes back the last order of this turn, wherever it was given, and shows the map without it. Does nothing if there
	 * is none.
	 */
	public void undo() {
		turn.undo();
		refreshMap();
	}

	/**
	 * Like {@link #undo()}, but shows this planet.
	 */
	public void undo(PlanetId shown) {
		turn.undo();
		refreshPlanet(shown);
	}

	/**
	 * Goes from the map to a planet, as it is now. Does nothing if the player can't see it.
	 */
	public void showPlanet(PlanetId id) {
		showPlanet(galaxy(), id);
	}

	private void showPlanet(GalaxySnapshot galaxy, PlanetId id) {
		if (galaxy.planet(id).isIdentified()) {
			refreshPlanet(galaxy, id);
			enable(planetStates);
		}
	}

	/**
	 * Goes from the map to a planet, where the given ships are chosen if they are there.
	 */
	public void showPlanet(PlanetId id, ShipGroupId marked) {
		GalaxySnapshot galaxy = galaxy();
		showPlanet(galaxy, id);
		planetView.mark(galaxy, marked);
	}

	/**
	 * Lets a planet of the player make something else, from the next turn on. An unfinished ship is taken apart, so
	 * nothing happens if the planet makes this already.
	 *
	 * @throws IllegalStateException if the player can't give orders to this planet
	 */
	public void produce(PlanetId id, Product product) {
		if (planets.produce(id, product)) {
			refreshPlanet(id);
		}
	}

	/**
	 * Gives a planet of the player another name.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(PlanetId id, String name) {
		return unlessRefused(planets.rename(id, name), () -> refreshPlanet(id));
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
	 * Goes to ship design, where the player finds the parts of an existing design instead of what was there.
	 */
	public void copyShipDesign(ShipType source) {
		shipDesign.start(new DesignDraft(source));
		showShipDesign();
	}

	/**
	 * Goes from the map to the list of ship designs, if the player's race is still in the game.
	 */
	public void showDesignList() {
		GalaxySnapshot galaxy = galaxy();
		refreshDesignList(galaxy);
		if (galaxy.techLevels().isPresent()) {
			enable(designListStates);
		}
	}

	private void refreshDesignList(GalaxySnapshot galaxy) {
		galaxy.techLevels().ifPresent(levels -> designList.show(galaxy, levels, designs.all()));
	}

	/**
	 * Removes a ship design that is no longer used.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(ShipType design) {
		return unlessRefused(designs.remove(design), () -> refreshDesignList(galaxy()));
	}

	/**
	 * Gives a ship design another name, and with it all its ships. If the same design already has this name, the two
	 * become one.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(ShipType design, String name) {
		return unlessRefused(designs.rename(design, name), () -> {
			refreshDesignList(galaxy());
			designList.mark(new TypedName(name).value());
		});
	}

	/**
	 * Lets the player's planets build a new kind of ship.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> define(ShipType design) {
		return designs.define(design);
	}

	/**
	 * Lets the player's planets research a new mix of techs.
	 *
	 * @return why it can't be, or empty if it can
	 */
	public Optional<String> define(ScienceDraft draft) {
		return unlessRefused(race.define(draft), this::refreshMap);
	}

	/**
	 * Removes a science that no planet of the player researches.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(Science science) {
		return unlessRefused(race.remove(science), this::refreshMap);
	}

	/**
	 * Goes from a planet to the map, where the player chooses the destination of some ships.
	 */
	public void chooseTarget(ShipGroupId id, int count) {
		chooseTarget(ships.mission(id, count), destination -> unlessRefused(ships.send(id, count, destination), this::showMap));
	}

	/**
	 * Goes from a planet to the map, where the player chooses the destination of a whole fleet.
	 *
	 * @param member any group of the fleet
	 */
	public void chooseFleetTarget(ShipGroupId member) {
		chooseTarget(fleets.mission(member), destination -> unlessRefused(fleets.send(member, destination), this::showMap));
	}

	/**
	 * Goes from a planet to the map, where the player chooses where a cargo route of this planet goes.
	 */
	public void chooseRoute(PlanetId source, Freight freight) {
		chooseTarget(planets.route(source, freight), destination -> setRoute(source, freight, destination));
	}

	private void chooseTarget(Mission mission, Function<PlanetId, Optional<String>> onChoose) {
		mapView.show(galaxy());
		mapView.showReach(mission.reachable());
		target.show(mission, onChoose);
		enable(targetStates);
	}

	/**
	 * Lets ships take goods from a planet of the player to another one every turn, and shows the first planet again.
	 *
	 * @return why it can't be, or empty if it can
	 */
	private Optional<String> setRoute(PlanetId source, Freight freight, PlanetId destination) {
		return unlessRefused(planets.setRoute(source, freight, destination), () -> showPlanet(source));
	}

	/**
	 * Ends a cargo route. Ships on their way go on.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> endRoute(PlanetId source, Freight freight) {
		return unlessRefused(planets.endRoute(source, freight), () -> refreshPlanet(source));
	}

	/**
	 * Shows the planet where the player has done something with ships, and chooses these if they are still there.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> follow(ShipOutcome outcome) {
		return switch (outcome) {
			case ShipOutcome.Stayed(PlanetId planet, ShipGroupId handled) -> {
				GalaxySnapshot galaxy = galaxy();
				refreshPlanet(galaxy, planet);
				planetView.mark(galaxy, handled);
				yield Optional.empty();
			}
			case ShipOutcome.Gone(PlanetId planet) -> {
				refreshPlanet(planet);
				yield Optional.empty();
			}
			case ShipOutcome.Refused(String reason) -> Optional.of(reason);
		};
	}

	/**
	 * Joins all ship groups of the player that have the same ships at the same place, and shows on the map what is left.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void joinShips() {
		ships.joinEqual();
		refreshMap();
	}

	/**
	 * Changes how the player treats another race. That race decides by itself how it treats the player.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void declare(RaceId other, Policy policy) {
		race.declare(other, policy);
		refreshMap();
	}

	/**
	 * Gives all votes of the player to a race, which can be their own. They stay there until the next such order.
	 *
	 * @throws IllegalStateException if the player can't give orders any more, or if the race has left the game
	 */
	public void voteFor(RaceId other) {
		race.voteFor(other);
		refreshMap();
	}

	/**
	 * Goes back to the map, which looks as the player left it, apart from the orders given meanwhile.
	 */
	public void showMap() {
		showMap(galaxy());
	}

	private void showMap(GalaxySnapshot galaxy) {
		refreshMap(galaxy);
		enable(mapStates);
	}

	/**
	 * Shows what an order has changed. After a refused one, everything stays as it is.
	 */
	private Optional<String> unlessRefused(Optional<String> refusal, Runnable show) {
		if (refusal.isEmpty()) {
			show.run();
		}
		return refusal;
	}

	private void enable(List<AppState> view) {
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
	public void leave() {
		Optional<SaveFailure> failure = turn.saveTo(autosave);
		saveWarning.show(failure);
		if (failure.isEmpty()) {
			leaveUnsaved();
		}
	}

	/**
	 * Goes back to the main menu with the game as it was last saved.
	 */
	public void leaveUnsaved() {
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
