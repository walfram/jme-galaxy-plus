package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.scene.Node;
import com.simsilica.lemur.Panel;
import galaxy.Science;
import galaxy.planet.PlanetId;
import galaxy.plus.game.command.PlayerTurn;
import galaxy.plus.game.command.RaceCommands;
import galaxy.plus.game.command.ShipCommands;
import galaxy.plus.game.command.Views;
import galaxy.plus.snapshot.DiplomacyFacts;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.snapshot.Policy;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.snapshot.draft.ScienceDraft;
import galaxy.plus.snapshot.report.TurnReport;
import galaxy.plus.widgets.TopBarControl;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopRightControl;
import galaxy.plus.widgets.map.DiplomacyWidget;
import galaxy.plus.widgets.map.MenuActions;
import galaxy.plus.widgets.map.PlanetInfoWidget;
import galaxy.plus.widgets.map.PlanetListWidget;
import galaxy.plus.widgets.map.ReportWidget;
import galaxy.plus.widgets.map.ScienceWidget;
import galaxy.plus.widgets.map.ShipGroupListWidget;
import galaxy.plus.widgets.map.TopMenuWidget;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;

import java.util.Optional;

/**
 * The widgets over the map. Only the top menu is visible until the player asks for another one or is
 * attacked. A click on a planet shows
 * what is known about it, and a second click shows the planet from close up. The lists of planets, ship groups and news find them on
 * the map. Only one of these lists, the list of races and that of sciences is open at a time.
 */
public final class StrategicUiState extends BaseAppState implements MapClicks, MenuActions {
	private final Node widgets = new Node("strategic-widgets");
	private final PlayerTurn turn;
	private final ShipCommands shipCommands;
	private final RaceCommands race;
	private final Views views;
	private final Runnable onEndTurn;
	private final Runnable onLeave;
	private GalaxySnapshot galaxy;
	private TurnReport report;
	private Optional<TopMenuWidget> topMenu = Optional.empty();
	private Optional<PlanetInfoWidget> planetInfo = Optional.empty();
	private Optional<PlanetListWidget> planetList = Optional.empty();
	private Optional<ShipGroupListWidget> shipGroupList = Optional.empty();
	private Optional<ReportWidget> reportWidget = Optional.empty();
	private Optional<DiplomacyWidget> diplomacy = Optional.empty();
	private Optional<ScienceWidget> sciences = Optional.empty();
	private Optional<PlanetId> shown = Optional.empty();
	// chosen in the list, at the planet that is shown or on their way
	private Optional<ShipGroupId> ships = Optional.empty();

	/**
	 * @param galaxy    as it is in this turn now
	 * @param onEndTurn plays the turn and shows what has changed
	 * @param onLeave   goes back to the main menu
	 */
	public StrategicUiState(GalaxySnapshot galaxy, PlayerTurn turn, Views views, Runnable onEndTurn, Runnable onLeave) {
		this.galaxy = galaxy;
		this.turn = turn;
		this.shipCommands = new ShipCommands(turn);
		this.race = new RaceCommands(turn);
		this.views = views;
		this.onEndTurn = onEndTurn;
		this.onLeave = onLeave;
		this.report = turn.report();
	}

	/**
	 * Shows what happened in a turn. If the player lost ships or was bombed, the report opens in place of another list.
	 */
	public void show(TurnReport next) {
		report = next;
		reportWidget.ifPresent(panel -> panel.show(report));
		if (report.isUrgent() && !isOpen(reportWidget)) {
			switchReport();
		}
	}

	/**
	 * Shows the galaxy as it is after a turn or an order. The planet the player looks at stays open, and the ring follows
	 * ships on their way until they arrive.
	 */
	public void show(GalaxySnapshot next) {
		galaxy = next;
		topMenu.ifPresent(menu -> {
			menu.show(galaxy);
			menu.offerUndo(turn.lastOrder());
		});
		planetList.ifPresent(list -> list.show(galaxy.planetRows()));
		shipGroupList.ifPresent(list -> list.show(galaxy.shipGroupRows(), galaxy.canJoinShips(), galaxy.approaches()));
		diplomacy.ifPresent(panel -> panel.show(new DiplomacyFacts(galaxy)));
		sciences.ifPresent(panel -> panel.show(galaxy.sciences(), galaxy.takesOrders()));
		shown.map(galaxy::planet).ifPresentOrElse(this::showPlanet, this::markFlight);
	}

	@Override
	public void click(Optional<PlanetSnapshot> planet, boolean twice) {
		choose(Optional.empty());
		reportWidget.ifPresent(ReportWidget::unmark);
		planet.ifPresentOrElse(this::showPlanet, this::closePlanet);
		if (twice) {
			planet.filter(PlanetSnapshot::isIdentified).map(PlanetSnapshot::id).ifPresent(views::showPlanet);
		}
	}

	/**
	 * Closes what is open, or leaves the game.
	 */
	@Override
	public void back() {
		if (shown.isPresent()) {
			closePlanet();
		} else if (isOpen(planetList) || isOpen(shipGroupList) || isOpen(reportWidget) || isOpen(diplomacy) || isOpen(sciences)) {
			closeLists();
		} else {
			onLeave.run();
		}
	}

	@Override
	public void switchPlanetList() {
		switchList(planetList);
	}

	@Override
	public void switchShipGroupList() {
		switchList(shipGroupList);
	}

	@Override
	public void switchReport() {
		switchList(reportWidget);
	}

	@Override
	public void switchDiplomacy() {
		switchList(diplomacy);
	}

	@Override
	public void switchSciences() {
		switchList(sciences);
	}

	@Override
	public void createShipDesign() {
		views.showShipDesign();
	}

	@Override
	public void showShipDesigns() {
		views.showDesignList();
	}

	@Override
	public void undo() {
		turn.undo();
		views.showMap();
	}

	@Override
	public void endTurn() {
		onEndTurn.run();
	}

	/**
	 * They are in the same corner, so the others close.
	 */
	private void switchList(Optional<? extends Panel> list) {
		boolean wasOpen = isOpen(list);
		closeLists();
		if (!wasOpen) {
			list.ifPresent(widgets::attachChild);
		}
	}

	private boolean isOpen(Optional<? extends Panel> list) {
		return list.filter(widgets::hasChild).isPresent();
	}

	private void closeLists() {
		planetList.ifPresent(Panel::removeFromParent);
		shipGroupList.ifPresent(Panel::removeFromParent);
		reportWidget.ifPresent(Panel::removeFromParent);
		diplomacy.ifPresent(Panel::removeFromParent);
		sciences.ifPresent(Panel::removeFromParent);
		if (shown.isEmpty()) {
			// without the list, nothing would tell what the ring is around
			closePlanet();
		}
	}

	private void create(ScienceDraft draft) {
		race.define(draft).ifPresentOrElse(this::tellAboutSciences, () -> {
			views.showMap();
			sciences.ifPresent(panel -> panel.finish(draft.science().name()));
		});
	}

	private void remove(Science science) {
		race.remove(science).ifPresentOrElse(this::tellAboutSciences, views::showMap);
	}

	private void tellAboutSciences(String refusal) {
		sciences.ifPresent(panel -> panel.tell(refusal));
	}

	private void joinShips() {
		shipCommands.joinEqual();
		views.showMap();
	}

	private void declare(RaceId other, Policy policy) {
		race.declare(other, policy);
		views.showMap();
	}

	private void voteFor(RaceId other) {
		race.voteFor(other);
		views.showMap();
	}

	private void findPlanet(PlanetId id) {
		choose(Optional.empty());
		PlanetSnapshot planet = galaxy.planet(id);
		getState(StrategicCameraState.class).lookAt(planet.coordinates());
		showPlanet(planet);
	}

	/**
	 * Shows the planet the ships are at, or the ships themselves if they are on their way.
	 */
	private void findShips(ShipGroupSnapshot group) {
		group.planet().ifPresentOrElse(this::findPlanet, () -> {
			closePlanet();
			getState(StrategicCameraState.class).lookAt(group.place());
		});
		choose(Optional.of(group.id()));
		if (shown.isEmpty()) {
			markFlight();
		}
	}

	private void choose(Optional<ShipGroupId> group) {
		ships = group;
		shipGroupList.ifPresent(list -> list.mark(ships));
	}

	/**
	 * Puts the ring around the chosen ships if they are on their way, and removes it if they aren't.
	 */
	private void markFlight() {
		StrategicViewState map = getState(StrategicViewState.class);
		ships.flatMap(galaxy::shipGroup).filter(group -> group.planet().isEmpty()).map(ShipGroupSnapshot::id)
				.ifPresentOrElse(map::mark, map::unmark);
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
		choose(Optional.empty());
		shown = Optional.empty();
		planetInfo.ifPresent(PlanetInfoWidget::removeFromParent);
		planetList.ifPresent(list -> list.mark(shown));
		getState(StrategicViewState.class).unmark();
	}

	private void viewPlanet() {
		shown.ifPresent(planet -> ships.ifPresentOrElse(group -> views.showPlanet(planet, group), () -> views.showPlanet(planet)));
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

		PlanetListWidget list = new PlanetListWidget(this::findPlanet, this::closeLists);
		list.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		planetList = Optional.of(list);

		ShipGroupListWidget groups = new ShipGroupListWidget(this::findShips, this::findPlanet, this::joinShips, this::closeLists);
		groups.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		shipGroupList = Optional.of(groups);

		ReportWidget news = new ReportWidget(report, this::findPlanet, this::closeLists);
		news.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		reportWidget = Optional.of(news);

		DiplomacyWidget others = new DiplomacyWidget(new DiplomacyFacts(galaxy), this::declare, this::voteFor, this::closeLists);
		others.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		diplomacy = Optional.of(others);

		ScienceWidget mixes = new ScienceWidget(this::create, this::remove, this::closeLists);
		mixes.addControl(new TopLeftControl(app.getCamera(), menuHeight));
		sciences = Optional.of(mixes);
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
