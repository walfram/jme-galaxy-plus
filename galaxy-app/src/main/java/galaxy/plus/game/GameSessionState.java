package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.state.AppState;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.Race;
import galaxy.Science;
import galaxy.context.GameContext;
import galaxy.order.CancelRoute;
import galaxy.order.DefineScience;
import galaxy.order.DefineShipType;
import galaxy.order.DiplomacyChange;
import galaxy.order.DisbandFleet;
import galaxy.order.GiftFleet;
import galaxy.order.GiftPartOfGroup;
import galaxy.order.JoinEqualShipGroups;
import galaxy.order.JoinFleetWithPartOfGroup;
import galaxy.order.LeaveFleet;
import galaxy.order.LoadFleet;
import galaxy.order.LoadPartOfGroup;
import galaxy.order.MergeFleets;
import galaxy.order.SendShipGroup;
import galaxy.order.NamePlanet;
import galaxy.order.NameShipType;
import galaxy.order.RemoveScience;
import galaxy.order.RemoveShipType;
import galaxy.order.RenameFleet;
import galaxy.order.ScrapFleet;
import galaxy.order.ScrapPartOfGroup;
import galaxy.order.SendFleet;
import galaxy.order.SendPartOfGroup;
import galaxy.order.SetRoute;
import galaxy.order.SplitShipGroup;
import galaxy.order.StartProduction;
import galaxy.order.UnloadFleet;
import galaxy.order.UnloadPartOfGroup;
import galaxy.order.UpgradeFleet;
import galaxy.order.UpgradePartOfGroup;
import galaxy.order.VoteFor;
import galaxy.planet.PlanetId;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFailure;
import galaxy.plus.saving.UndoHistory;
import galaxy.plus.snapshot.Freight;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.ProductionChoices;
import galaxy.plus.snapshot.RoutePlan;
import galaxy.plus.snapshot.ShipDesign;
import galaxy.plus.snapshot.draft.DesignDraft;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.plus.snapshot.draft.TypedName;
import galaxy.plus.snapshot.report.LastTurn;
import galaxy.production.PlanetFactory;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.upgrade.UpgradeTarget;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Holds the game that is being played. It is attached only while there is one, and brings the states that show it:
 * those of the map, of choosing a target there, of a single planet, of ship design and of the list of designs. Only one of these views is enabled at a time.
 */
public final class GameSessionState extends BaseAppState {
	private final RaceId player;
	private final Autosave autosave;
	private final Runnable onLeave;
	private final TurnRunner turns;
	private final StrategicViewState mapView;
	private final StrategicUiState mapUi;
	private final EndingState ending;
	private final SaveWarningState saveWarning;
	private final List<AppState> mapStates;
	private final PlanetViewState planetView = new PlanetViewState();
	private final ShipDesignState shipDesign = new ShipDesignState();
	private final DesignListState designList = new DesignListState();
	private final TargetState target = new TargetState();
	private final List<AppState> targetStates;
	private final List<AppState> planetStates;
	private final List<AppState> designStates;
	private final List<AppState> designListStates;
	private final UndoHistory history = new UndoHistory();
	private PlayedGame played;
	// not while a turn runs, because a turn that failed halfway leaves the game half changed
	private boolean saveOnClose = true;

	/**
	 * @param played   a new game, or one to continue
	 * @param autosave saves this game after every turn and when it is closed
	 * @param onLeave  is called when the player has left the game, but not when the program closes
	 */
	public GameSessionState(PlayedGame played, Autosave autosave, Runnable onLeave) {
		this.played = played;
		this.player = played.player();
		this.autosave = autosave;
		this.onLeave = onLeave;
		this.turns = new TurnRunner(new Opponents(played.races(), player).players());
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
	 * Another one after the player has taken an order back.
	 */
	private GameContext game() {
		return played.game();
	}

	/**
	 * What the player sees now.
	 */
	public GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game(), player, played.races());
	}

	/**
	 * Lets the opponents give their orders, plays a turn, saves the game, and shows on the map what has become of the
	 * galaxy.
	 *
	 * @throws IllegalStateException if the game is over
	 */
	public void endTurn() {
		// keeps the player's orders if the turn fails
		autosave.save(played);
		saveOnClose = false;
		turns.play(game());
		saveOnClose = true;
		history.clear();
		played = played.with(new LastTurn(game(), player).report());
		refreshMap();
		mapUi.show(played.report());
		saveWarning.show(autosave.save(played));
	}

	private void refreshMap() {
		refreshMap(galaxy());
	}

	private void refreshMap(GalaxySnapshot galaxy) {
		mapView.show(galaxy);
		mapUi.show(galaxy);
		mapUi.offerUndo(history.last());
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
		planetView.show(galaxy, id, choices(galaxy, id));
		planetView.offerUndo(history.last());
	}

	/**
	 * Takes back the last order of this turn, wherever it was given, and shows the map without it. Does nothing if there
	 * is none.
	 */
	public void undo() {
		history.takeBack().ifPresent(before -> played = before);
		refreshMap();
	}

	/**
	 * Like {@link #undo()}, but shows this planet.
	 */
	public void undo(PlanetId shown) {
		history.takeBack().ifPresent(before -> played = before);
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
	public void showPlanet(PlanetId id, ShipGroupId ships) {
		GalaxySnapshot galaxy = galaxy();
		showPlanet(galaxy, id);
		planetView.mark(galaxy, ships);
	}

	/**
	 * Lets a planet of the player make something else, from the next turn on. An unfinished ship is taken apart, so
	 * nothing happens if the planet makes this already.
	 *
	 * @throws IllegalStateException if the player can't give orders to this planet
	 */
	public void produce(PlanetId id, Product product) {
		Planet planet = game().planets().findById(id);
		if (game().productions().atPlanet(planet).map(Production::product).filter(product::equals).isPresent()) {
			return;
		}
		perform("production of planet " + planet.name(), () -> new StartProduction(race(), planet, new PlanetFactory(planet, game().shipGroups()).productionOf(product)));
		refreshPlanet(id);
	}

	/**
	 * Gives a planet of the player another name.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(PlanetId id, String name) {
		TypedName typed = new TypedName(name);
		Optional<String> refusal = typed.problem().or(() -> give("renaming planet " + typed.value(), () -> new NamePlanet(race(), game().planets().findById(id), typed.value())));
		if (refusal.isEmpty()) {
			refreshPlanet(id);
		}
		return refusal;
	}

	/**
	 * Empty if the player can't give orders to this planet.
	 */
	private Optional<ProductionChoices> choices(GalaxySnapshot galaxy, PlanetId id) {
		return galaxy.takesOrders() && galaxy.planet(id).belongsTo(player)
				? Optional.of(new ProductionChoices(game(), game().planets().findById(id)))
				: Optional.empty();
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
		galaxy.techLevels().ifPresent(levels -> designList.show(galaxy, levels, race().shipTypes().all().stream()
				.map(type -> new ShipDesign(type, race(), game()))
				.toList()));
	}

	/**
	 * Removes a ship design that is no longer used.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(ShipType design) {
		Optional<String> refusal = give("removing " + design.name(), () -> new RemoveShipType(race(), design));
		if (refusal.isEmpty()) {
			refreshDesignList(galaxy());
		}
		return refusal;
	}

	/**
	 * Gives a ship design another name, and with it all its ships. If the same design already has this name, the two
	 * become one.
	 *
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> rename(ShipType design, String name) {
		TypedName typed = new TypedName(name);
		Optional<String> refusal = typed.problem().or(() -> give("renaming " + design.name(), () -> new NameShipType(race(), design, typed.value())));
		if (refusal.isEmpty()) {
			refreshDesignList(galaxy());
			designList.mark(typed.value());
		}
		return refusal;
	}

	/**
	 * Lets the player's planets build a new kind of ship.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> define(ShipType design) {
		return give("designing " + design.name(), () -> new DefineShipType(race(), design));
	}

	/**
	 * Lets the player's planets research a new mix of techs.
	 *
	 * @return why it can't be, or empty if it can
	 */
	public Optional<String> define(ScienceDraft draft) {
		Optional<String> refusal = draft.problem().or(() -> give("creating science " + draft.science().name(), () -> new DefineScience(race(), draft.science())));
		if (refusal.isEmpty()) {
			refreshMap();
		}
		return refusal;
	}

	/**
	 * Removes a science that no planet of the player researches.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> remove(Science science) {
		Optional<String> refusal = give("removing science " + science.name(), () -> new RemoveScience(race(), science));
		if (refusal.isEmpty()) {
			refreshMap();
		}
		return refusal;
	}

	/**
	 * Goes from a planet to the map, where the player chooses the destination of some ships.
	 */
	public void chooseTarget(ShipGroupId id, int ships) {
		ShipGroup group = group(id);
		Mission mission = new Mission(game(), group, ships, origin(group));
		chooseTarget(mission, destination -> send(id, ships, destination));
	}

	/**
	 * Goes from a planet to the map, where the player chooses the destination of a whole fleet.
	 *
	 * @param member any group of the fleet
	 */
	public void chooseFleetTarget(ShipGroupId member) {
		ShipGroup group = group(member);
		chooseTarget(new Mission(game(), fleetOf(member), group, origin(group)), destination -> sendFleet(member, destination));
	}

	/**
	 * Goes from a planet to the map, where the player chooses where a cargo route of this planet goes.
	 */
	public void chooseRoute(PlanetId source, Freight freight) {
		Mission mission = new RoutePlan(game(), race(), game().planets().findById(source), freight).mission();
		chooseTarget(mission, destination -> setRoute(source, freight, destination));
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
	public Optional<String> setRoute(PlanetId source, Freight freight, PlanetId destination) {
		if (source.equals(destination)) {
			return Optional.of("Choose another planet, because the route starts here");
		}
		Optional<String> refusal = give("route: " + freight.label(), () ->
				new SetRoute(race(), game().planets().findById(source), freight.cargo(), game().planets().findById(destination)));
		if (refusal.isEmpty()) {
			showPlanet(source);
		}
		return refusal;
	}

	/**
	 * Ends a cargo route. Ships on their way go on.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> endRoute(PlanetId source, Freight freight) {
		Optional<String> refusal = give("ending route: " + freight.label(), () -> new CancelRoute(race(), game().planets().findById(source), freight.cargo()));
		if (refusal.isEmpty()) {
			refreshPlanet(source);
		}
		return refusal;
	}

	/**
	 * Sends ships of a group to a planet when the turn ends, and shows the map if the game allows it. The others of the
	 * group stay where they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> send(ShipGroupId id, int ships, PlanetId destination) {
		Optional<String> refusal = give("sending " + label(id, ships), () -> new SendPartOfGroup(race(), group(id), ships, new ShipGroupId(), origin(group(id)), game().planets().findById(destination)));
		if (refusal.isEmpty()) {
			showMap();
		}
		return refusal;
	}

	/**
	 * Sends a whole fleet to a planet when the turn ends, and shows the map if the game allows it.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> sendFleet(ShipGroupId member, PlanetId destination) {
		String fleet = fleetOf(member);
		Optional<String> refusal = give("sending " + fleet, () -> new SendFleet(race(), fleet, game().planets().findById(destination)));
		if (refusal.isEmpty()) {
			showMap();
		}
		return refusal;
	}

	/**
	 * Lets ships that were to leave a planet stay there, with the whole fleet if they are in one.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> stay(ShipGroupId id) {
		Planet planet = origin(group(id));
		return handle("letting ships stay", id, id, () -> game().shipGroups().fleetOf(group(id))
				.<Order>map(fleet -> new SendFleet(race(), fleet, planet))
				.orElseGet(() -> new SendShipGroup(race(), group(id), planet, planet)));
	}

	/**
	 * Loads ships of a group with as much of the planet's goods as there is and as fits. The others of the group stay
	 * as they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> load(ShipGroupId id, int ships, Goods goods) {
		ShipGroupId loaded = new ShipGroupId();
		return handle("loading " + label(id, ships), id, loaded, () -> {
			ShipGroup group = group(id);
			double space = new ShipGroup(group, ships).availableCapacity();
			return new LoadPartOfGroup(race(), group, ships, loaded, goods.cargo(space));
		});
	}

	/**
	 * Unloads everything from ships of a group. Colonists settle a free planet.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> unload(ShipGroupId id, int ships) {
		ShipGroupId unloaded = new ShipGroupId();
		return handle("unloading " + label(id, ships), id, unloaded, () -> new UnloadPartOfGroup(race(), group(id), ships, unloaded));
	}

	/**
	 * Upgrades ships of a group with the effort of the planet they are at. The others of the group stay as they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> upgrade(ShipGroupId id, int ships, UpgradeTarget target) {
		ShipGroupId upgraded = new ShipGroupId();
		return handle("upgrading " + label(id, ships), id, upgraded, () -> new UpgradePartOfGroup(race(), group(id), ships, upgraded, target));
	}

	/**
	 * Takes ships of a group apart at the planet they are at, which gets what is left. The others of the group stay as
	 * they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> scrap(ShipGroupId id, int ships) {
		return partWith("scrapping " + label(id, ships), id, () -> new ScrapPartOfGroup(race(), group(id), ships));
	}

	/**
	 * Gives ships of a group to another race. The others of the group stay as they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> giveShips(ShipGroupId id, int ships, RaceId recipient) {
		return partWith("giving %s to %s".formatted(label(id, ships), recipient.value()), id,
				() -> new GiftPartOfGroup(race(), group(id), ships, new ShipGroupId(), game().races().raceById(recipient)));
	}

	/**
	 * Gives a whole fleet to another race.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> giveFleet(ShipGroupId member, RaceId recipient) {
		String fleet = fleetOf(member);
		return partWith("giving %s to %s".formatted(fleet, recipient.value()), member, () -> new GiftFleet(race(), fleet, game().races().raceById(recipient)));
	}

	/**
	 * Does something after which the player no longer has the ships, and shows the planet they were at.
	 */
	private Optional<String> partWith(String what, ShipGroupId id, Supplier<Order> order) {
		// afterwards there may be no group to ask
		Optional<PlanetId> planet = game().shipGroups().planetInReach(group(id)).map(Planet::planetId);
		Optional<String> refusal = give(what, order);
		if (refusal.isEmpty()) {
			planet.ifPresent(this::refreshPlanet);
		}
		return refusal;
	}

	/**
	 * Puts ships of a group into a new fleet. The others of the group stay as they are.
	 *
	 * @return why it can't be, or empty if it can
	 */
	public Optional<String> startFleet(ShipGroupId id, int ships, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem()
				.or(() -> game().shipGroups().hasFleet(race(), typed.value()) ? Optional.of("There already is a fleet " + typed.value()) : Optional.empty())
				.or(() -> joinFleet(id, ships, typed.value()));
	}

	/**
	 * Puts ships of a group into a fleet at the same place. The others of the group stay as they are.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> joinFleet(ShipGroupId id, int ships, String fleet) {
		ShipGroupId joined = new ShipGroupId();
		return handle("%s joining %s".formatted(label(id, ships), fleet), id, joined, () -> new JoinFleetWithPartOfGroup(race(), group(id), ships, joined, fleet));
	}

	/**
	 * Takes ships of a group out of their fleet. The others of the group stay in it.
	 *
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> leaveFleet(ShipGroupId id, int ships) {
		ShipGroupId separated = new ShipGroupId();
		// ships that are split off are in no fleet
		return handle("taking out " + label(id, ships), id, separated, () -> ships == group(id).groupSize()
				? new LeaveFleet(race(), group(id))
				: new SplitShipGroup(race(), group(id), ships, separated));
	}

	/**
	 * Gives a fleet another name.
	 *
	 * @param member any group of the fleet
	 * @return why it can't have this name, or empty if it can
	 */
	public Optional<String> renameFleet(ShipGroupId member, String name) {
		TypedName typed = new TypedName(name);
		return typed.problem().or(() -> handle("renaming " + fleetOf(member), member, member, () -> new RenameFleet(race(), fleetOf(member), typed.value())));
	}

	/**
	 * Ends a fleet. Its groups stay where they are.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> breakUpFleet(ShipGroupId member) {
		return handle("breaking up " + fleetOf(member), member, member, () -> new DisbandFleet(race(), fleetOf(member)));
	}

	/**
	 * Moves all groups of a fleet to another one at the same place.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> mergeFleet(ShipGroupId member, String into) {
		return handle("%s joining %s".formatted(fleetOf(member), into), member, member, () -> new MergeFleets(race(), fleetOf(member), into));
	}

	/**
	 * Loads a fleet with as much of the planet's goods as there is and as fits. Groups with other cargo stay as they are.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> loadFleet(ShipGroupId member, Goods goods) {
		return handle("loading " + fleetOf(member), member, member, () -> new LoadFleet(race(), fleetOf(member), goods.cargo(1.0)));
	}

	/**
	 * Unloads everything from a fleet. Colonists settle a free planet.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> unloadFleet(ShipGroupId member) {
		return handle("unloading " + fleetOf(member), member, member, () -> new UnloadFleet(race(), fleetOf(member)));
	}

	/**
	 * Upgrades a whole fleet with the effort of the planet it is at.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> upgradeFleet(ShipGroupId member, UpgradeTarget target) {
		return handle("upgrading " + fleetOf(member), member, member, () -> new UpgradeFleet(race(), fleetOf(member), target));
	}

	/**
	 * Takes all ships of a fleet apart at the planet they are at, which gets what is left.
	 *
	 * @param member any group of the fleet
	 * @return why the game refused it, or empty if it didn't
	 */
	public Optional<String> scrapFleet(ShipGroupId member) {
		return partWith("scrapping " + fleetOf(member), member, () -> new ScrapFleet(race(), fleetOf(member)));
	}

	private String fleetOf(ShipGroupId member) {
		return game().shipGroups().fleetOf(group(member)).orElseThrow(() -> new IllegalStateException("These ships are in no fleet"));
	}

	/**
	 * Does something with ships that stay at their planet, which is shown with these ships chosen.
	 *
	 * @param part the ID the ships get if others of their group stay behind
	 */
	private Optional<String> handle(String what, ShipGroupId id, ShipGroupId part, Supplier<Order> order) {
		Optional<String> refusal = give(what, order);
		if (refusal.isEmpty()) {
			// they are probably the ones to do something else with next
			ShipGroup handled = game().shipGroups().findById(part).orElseGet(() -> group(id));
			PlanetId planet = game().shipGroups().planetInReach(handled).orElseThrow().planetId();
			GalaxySnapshot galaxy = galaxy();
			refreshPlanet(galaxy, planet);
			planetView.mark(galaxy, handled.shipGroupId());
		}
		return refusal;
	}

	/**
	 * Joins all ship groups of the player that have the same ships at the same place, and shows on the map what is left.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void joinShips() {
		perform("joining equal groups", () -> new JoinEqualShipGroups(race()));
		refreshMap();
	}

	/**
	 * Changes how the player treats another race. That race decides by itself how it treats the player.
	 *
	 * @throws IllegalStateException if the player can't give orders any more
	 */
	public void declare(RaceId other, Policy policy) {
		perform("%s: %s".formatted(other.value(), policy.label()), () -> new DiplomacyChange(race(), game().races().raceById(other), policy.diplomacy()));
		refreshMap();
	}

	/**
	 * Gives all votes of the player to a race, which can be their own. They stay there until the next such order.
	 *
	 * @throws IllegalStateException if the player can't give orders any more, or if the race has left the game
	 */
	public void voteFor(RaceId other) {
		perform("voting for " + other.value(), () -> new VoteFor(race(), game().races().raceById(other)));
		refreshMap();
	}

	private String label(ShipGroupId id, int ships) {
		return game().shipGroups().findById(id).map(group -> "%d x %s".formatted(ships, group.type().name())).orElse("ships");
	}

	private ShipGroup group(ShipGroupId id) {
		return game().shipGroups().findById(id).orElseThrow(() -> new IllegalStateException("These ships are no longer in the game"));
	}

	private Planet origin(ShipGroup group) {
		return game().shipGroups().departurePlanet(group)
				.orElseThrow(() -> new IllegalStateException("%s can't be sent now".formatted(group.label())));
	}

	/**
	 * Gives an order that the player can take back.
	 *
	 * @param what it does, as it follows the word "Undo"
	 * @throws IllegalStateException    if the game refuses it now
	 * @throws IllegalArgumentException if the game would always refuse it
	 */
	private void perform(String what, Supplier<Order> order) {
		history.record(what, played, () -> game().give(order.get()));
	}

	/**
	 * @return why the game refused the order, or empty if it didn't
	 */
	private Optional<String> give(String what, Supplier<Order> order) {
		try {
			perform(what, order);
			return Optional.empty();
		} catch (IllegalArgumentException | IllegalStateException refusal) {
			return Optional.of(refusal.getMessage());
		}
	}

	private Race race() {
		return game().races().playing().stream().filter(race -> race.raceId().equals(player)).findFirst()
				.orElseThrow(() -> new IllegalStateException("%s has left the game".formatted(player.value())));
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
		Optional<SaveFailure> failure = autosave.save(played);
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
			autosave.save(played);
		}
	}
}
