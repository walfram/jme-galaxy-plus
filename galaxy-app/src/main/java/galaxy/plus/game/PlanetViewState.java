package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.math.Transform;
import com.jme3.renderer.Camera;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import galaxy.Product;
import galaxy.planet.PlanetId;
import galaxy.plus.game.command.FleetCommands;
import galaxy.plus.game.command.ShipCommands;
import galaxy.plus.game.command.ShipOutcome;
import galaxy.plus.scene.PlanetGlobe;
import galaxy.plus.scene.RaceColours;
import galaxy.plus.scene.ShipModel;
import galaxy.plus.scene.ShipOrbit;
import galaxy.plus.snapshot.Freight;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetRoutes;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.snapshot.ProductionChoices;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.snapshot.ships.ShipGroupFacts;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopRightControl;
import galaxy.plus.widgets.planet.FleetOrders;
import galaxy.plus.widgets.planet.PlanetColumnWidget;
import galaxy.plus.widgets.planet.PlanetOrders;
import galaxy.plus.widgets.planet.ShipGroupsWidget;
import galaxy.plus.widgets.planet.ShipOrders;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.upgrade.UpgradeTarget;
import jme3utilities.mesh.Icosphere;
import shared.jme.mesh.FlatShadedMesh;

import java.util.List;
import java.util.Optional;

/**
 * One planet from close up, with a ship for each ship group there. The nodes and widgets stay the same, only the
 * planet they show changes. The player names their planets here, and chooses what
 * these make, where their cargo routes go, which ships leave, what they carry, which form a fleet, and which are upgraded, scrapped or given away.
 */
public final class PlanetViewState extends BaseAppState implements ShipOrders, FleetOrders, PlanetOrders {
	private static final int REFINEMENT = 3;

	private final Node planetNode = new Node("planet");
	private final Node globeNode = new Node("globe");
	private final Node shipsNode = new Node("ships");
	private final Node widgets = new Node("planet-widgets");

	private final Mesh sphere = new FlatShadedMesh(new Icosphere(REFINEMENT, 1f));

	private final ShipCommands shipCommands;
	private final FleetCommands fleetCommands;

	private Optional<PlanetColumnWidget> planetWidget = Optional.empty();
	private Optional<ShipGroupsWidget> shipsWidget = Optional.empty();
	private Optional<PlanetId> shown = Optional.empty();

	public PlanetViewState(ShipCommands shipCommands, FleetCommands fleetCommands) {
		this.shipCommands = shipCommands;
		this.fleetCommands = fleetCommands;
	}

	/**
	 * Call it before enabling this state, or while it is enabled to show something else.
	 *
	 * @param choices what the player can let the planet make, or empty if it doesn't take their orders
	 */
	public void show(GalaxySnapshot galaxy, PlanetId id, Optional<ProductionChoices> choices) {
		shown = Optional.of(id);
		PlanetSnapshot planet = galaxy.planet(id);
		List<ShipGroupSnapshot> ships = galaxy.shipsAt(id);
		RaceColours colours = new RaceColours(galaxy.races());
		AssetManager assets = getApplication().getAssetManager();

		PlanetGlobe globe = new PlanetGlobe(planet, sphere, colours.of(planet.owner()), assets);
		globeNode.detachAllChildren();
		globeNode.attachChild(globe);

		shipsNode.detachAllChildren();
		List<Transform> places = new ShipOrbit(globe.radius()).places(ships.size());
		for (int i = 0; i < places.size(); i++) {
			ShipGroupSnapshot group = ships.get(i);
			ShipModel ship = new ShipModel("ship group " + group.id().value(), group.design(), colours.of(Optional.of(group.owner())), assets);
			ship.setLocalTransform(places.get(i));
			shipsNode.attachChild(ship);
		}

		planetWidget.ifPresent(widget -> widget.show(new PlanetFacts(planet), choices, new PlanetRoutes(galaxy, id)));
		shipsWidget.ifPresent(widget -> widget.show(new ShipGroupFacts(galaxy, id)));
	}

	/**
	 * @param last what the last order of this turn did, or empty if there is none to take back
	 */
	public void offerUndo(Optional<String> last) {
		planetWidget.ifPresent(widget -> widget.offerUndo(last));
	}

	@Override
	public void update(float tpf) {
		shipsWidget.ifPresent(ShipGroupsWidget::refresh);
	}

	/**
	 * Chooses one of the groups at the planet that is shown.
	 */
	public void mark(GalaxySnapshot galaxy, ShipGroupId group) {
		shown.ifPresent(id -> shipsWidget.ifPresent(widget -> widget.show(new ShipGroupFacts(galaxy, id), group)));
	}

	@Override
	public void send(ShipGroupId group, int ships) {
		getState(GameSessionState.class).chooseTarget(group, ships);
	}

	@Override
	public void stay(ShipGroupId group) {
		follow(shipCommands.stay(group));
	}

	@Override
	public void load(ShipGroupId group, int ships, Goods goods) {
		follow(shipCommands.load(group, ships, goods));
	}

	@Override
	public void unload(ShipGroupId group, int ships) {
		follow(shipCommands.unload(group, ships));
	}

	@Override
	public void upgrade(ShipGroupId group, int ships, UpgradeTarget target) {
		follow(shipCommands.upgrade(group, ships, target));
	}

	@Override
	public void scrap(ShipGroupId group, int ships) {
		follow(shipCommands.scrap(group, ships));
	}

	@Override
	public void startFleet(ShipGroupId group, int ships, String name) {
		follow(fleetCommands.start(group, ships, name));
	}

	@Override
	public void joinFleet(ShipGroupId group, int ships, String name) {
		follow(fleetCommands.join(group, ships, name));
	}

	@Override
	public void leaveFleet(ShipGroupId group, int ships) {
		follow(fleetCommands.leave(group, ships));
	}

	@Override
	public void renameFleet(ShipGroupId member, String name) {
		follow(fleetCommands.rename(member, name));
	}

	@Override
	public void breakUpFleet(ShipGroupId member) {
		follow(fleetCommands.breakUp(member));
	}

	@Override
	public void mergeFleet(ShipGroupId member, String into) {
		follow(fleetCommands.merge(member, into));
	}

	@Override
	public void loadFleet(ShipGroupId member, Goods goods) {
		follow(fleetCommands.load(member, goods));
	}

	@Override
	public void unloadFleet(ShipGroupId member) {
		follow(fleetCommands.unload(member));
	}

	@Override
	public void upgradeFleet(ShipGroupId member, UpgradeTarget target) {
		follow(fleetCommands.upgrade(member, target));
	}

	@Override
	public void scrapFleet(ShipGroupId member) {
		follow(fleetCommands.scrap(member));
	}

	@Override
	public void sendFleet(ShipGroupId member) {
		getState(GameSessionState.class).chooseFleetTarget(member);
	}

	@Override
	public void give(ShipGroupId group, int ships, RaceId recipient) {
		follow(shipCommands.give(group, ships, recipient));
	}

	@Override
	public void giveFleet(ShipGroupId member, RaceId recipient) {
		follow(fleetCommands.give(member, recipient));
	}

	private void follow(ShipOutcome outcome) {
		getState(GameSessionState.class).follow(outcome).ifPresent(text -> shipsWidget.ifPresent(widget -> widget.tell(text)));
	}

	@Override
	public void chooseRoute(Freight freight) {
		shown.ifPresent(id -> getState(GameSessionState.class).chooseRoute(id, freight));
	}

	@Override
	public void endRoute(Freight freight) {
		shown.flatMap(id -> getState(GameSessionState.class).endRoute(id, freight))
				.ifPresent(refusal -> planetWidget.ifPresent(widget -> widget.tell(refusal)));
	}

	@Override
	public void leave() {
		getState(GameSessionState.class).showMap();
	}

	@Override
	public void rename(String name) {
		shown.flatMap(id -> getState(GameSessionState.class).rename(id, name))
				.ifPresent(refusal -> planetWidget.ifPresent(widget -> widget.tell(refusal)));
	}

	@Override
	public void undo() {
		shown.ifPresent(getState(GameSessionState.class)::undo);
	}

	@Override
	public void produce(Product product) {
		shown.ifPresent(id -> getState(GameSessionState.class).produce(id, product));
	}

	@Override
	protected void initialize(Application app) {
		planetNode.attachChild(globeNode);
		planetNode.attachChild(shipsNode);

		Camera camera = app.getCamera();
		PlanetColumnWidget planet = new PlanetColumnWidget(this);
		planet.addControl(new TopRightControl(camera));
		ShipGroupsWidget ships = new ShipGroupsWidget(this, this);
		ships.addControl(new TopLeftControl(camera));
		widgets.attachChild(planet);
		widgets.attachChild(ships);
		planetWidget = Optional.of(planet);
		shipsWidget = Optional.of(ships);
	}

	@Override
	protected void onEnable() {
		// a box left ticked during an earlier visit is easily missed
		shipsWidget.ifPresent(ShipGroupsWidget::untickWholeFleet);
		SimpleApplication app = (SimpleApplication) getApplication();
		app.getRootNode().attachChild(planetNode);
		app.getGuiNode().attachChild(widgets);
	}

	@Override
	protected void onDisable() {
		planetNode.removeFromParent();
		widgets.removeFromParent();
	}

	@Override
	protected void cleanup(Application app) {
		planetNode.detachAllChildren();
		widgets.detachAllChildren();
	}
}
