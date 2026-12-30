package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import galaxy.GalaxyMap;
import galaxy.planet.PlanetId;
import galaxy.plus.scene.FlightModel;
import galaxy.plus.scene.MapPath;
import galaxy.plus.scene.PlanetGeometry;
import galaxy.plus.scene.PlanetPicking;
import galaxy.plus.scene.RaceColours;
import galaxy.plus.scene.RouteModel;
import galaxy.plus.scene.SelectionRing;
import galaxy.plus.scene.UnknownShipsModel;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.ship.ShipGroupId;
import jme3utilities.mesh.Icosphere;

import java.util.List;
import java.util.Optional;

/**
 * The map of the galaxy: its planets in the xz plane, the ships between them, the player's cargo routes, and a ring around the planet or
 * ships the player looks at.
 */
public final class StrategicViewState extends BaseAppState {
	private static final int REFINEMENT = 2;
	private static final ColorRGBA WITHIN_REACH = new ColorRGBA().setAsSrgb(0.30f, 0.85f, 0.45f, 1f);

	private final Mesh sphere = new Icosphere(REFINEMENT, 1f);
	// few enough lines to look through it
	private final Mesh outline = new Icosphere(1, 1f);
	private final Node galaxyNode = new Node("galaxy");
	private final Node planetsNode = new Node("planets");
	private final Node flightsNode = new Node("flights");
	private final Node unknownNode = new Node("unknown-ships");
	private final Node routesNode = new Node("cargo-routes");
	private final Node reachNode = new Node("reach");
	private final Node marksNode = new Node("marks");
	private GalaxySnapshot galaxy;

	public StrategicViewState(GalaxySnapshot galaxy) {
		this.galaxy = galaxy;
	}

	/**
	 * Shows the galaxy as it is after orders or a turn. The ring of the planet the player looks at stays, because
	 * planets don't move. Those of planets within reach are gone.
	 */
	public void show(GalaxySnapshot next) {
		galaxy = next;
		planetsNode.detachAllChildren();
		flightsNode.detachAllChildren();
		unknownNode.detachAllChildren();
		routesNode.detachAllChildren();
		reachNode.detachAllChildren();
		RaceColours colours = new RaceColours(galaxy.races());
		galaxy.planets().forEach(planet -> planetsNode.attachChild(
				new PlanetGeometry(planet, planet.isIdentified() ? sphere : outline, colours.of(planet.owner()), getApplication().getAssetManager())));
		GalaxyMap map = new GalaxyMap(galaxy.mapSize());
		galaxy.ships().forEach(group -> group.journey().ifPresent(journey -> flightsNode.attachChild(
				new FlightModel(group, new MapPath(map, group.place(), journey.goal()), colours.of(Optional.of(group.owner())),
						getApplication().getCamera(), getApplication().getAssetManager()))));
		galaxy.approaches().forEach(ships -> unknownNode.attachChild(new UnknownShipsModel(ships, new MapPath(map, ships.place(), ships.goal()),
				getApplication().getCamera(), getApplication().getAssetManager())));
		galaxy.unidentified().forEach(place -> unknownNode.attachChild(new UnknownShipsModel(place, getApplication().getCamera(), getApplication().getAssetManager())));
		galaxy.routes().forEach(route -> routesNode.attachChild(new RouteModel(
				new MapPath(map, galaxy.planet(route.source()).coordinates(), galaxy.planet(route.destination()).coordinates()), route.isInReach(),
				getApplication().getCamera(), getApplication().getAssetManager())));
	}

	/**
	 * Puts a ring around each planet that ships can be sent to.
	 */
	public void showReach(List<PlanetId> planets) {
		reachNode.detachAllChildren();
		planets.forEach(id -> addRing(id, WITHIN_REACH, reachNode));
	}

	/**
	 * The planet under the mouse.
	 */
	public Optional<PlanetSnapshot> pickedPlanet() {
		return new PlanetPicking(planetsNode, getApplication().getInputManager(), getApplication().getCamera())
				.planet().map(PlanetGeometry::planet);
	}

	public void mark(PlanetId id) {
		unmark();
		addRing(id, ColorRGBA.White, marksNode);
	}

	/**
	 * Puts the ring around ships on their way.
	 */
	public void mark(ShipGroupId ships) {
		unmark();
		flightsNode.getChildren().stream()
				.map(FlightModel.class::cast)
				.filter(flight -> flight.isOf(ships))
				.forEach(flight -> {
					SelectionRing ring = ring(ColorRGBA.White);
					ring.surround(flight);
					marksNode.attachChild(ring);
				});
	}

	private SelectionRing ring(ColorRGBA colour) {
		return new SelectionRing(colour, getApplication().getCamera(), getApplication().getAssetManager());
	}

	private void addRing(PlanetId id, ColorRGBA colour, Node rings) {
		planetsNode.getChildren().stream()
				.map(PlanetGeometry.class::cast)
				.filter(geometry -> geometry.planet().id().equals(id))
				.forEach(geometry -> {
					SelectionRing ring = ring(colour);
					ring.surround(geometry);
					rings.attachChild(ring);
				});
	}

	public void unmark() {
		marksNode.detachAllChildren();
	}

	@Override
	protected void initialize(Application app) {
		show(galaxy);
		galaxyNode.attachChild(planetsNode);
		galaxyNode.attachChild(flightsNode);
		galaxyNode.attachChild(unknownNode);
		galaxyNode.attachChild(routesNode);
		galaxyNode.attachChild(reachNode);
		galaxyNode.attachChild(marksNode);
	}

	@Override
	protected void onEnable() {
		((SimpleApplication) getApplication()).getRootNode().attachChild(galaxyNode);
	}

	@Override
	protected void onDisable() {
		galaxyNode.removeFromParent();
	}

	@Override
	protected void cleanup(Application app) {
		galaxyNode.detachAllChildren();
	}
}
