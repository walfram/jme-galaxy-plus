package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.math.Transform;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.scene.PlanetGlobe;
import galaxy.plus.scene.RaceColours;
import galaxy.plus.scene.ShipHull;
import galaxy.plus.scene.ShipOrbit;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetFacts;
import galaxy.plus.snapshot.PlanetSnapshot;
import galaxy.plus.snapshot.ShipGroupFacts;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.plus.widgets.PlanetWidget;
import galaxy.plus.widgets.ShipGroupsWidget;
import galaxy.plus.widgets.TopLeftControl;
import galaxy.plus.widgets.TopRightControl;
import jme3utilities.mesh.Icosphere;
import shared.jme.material.LightingMaterial;
import shared.jme.mesh.FlatShadedMesh;

import java.util.List;
import java.util.Optional;

/**
 * One planet from close up, with a ship for each ship group there. The nodes and widgets stay the same, only the
 * planet they show changes.
 */
public final class PlanetViewState extends BaseAppState {
	private static final int REFINEMENT = 3;

	private final Node planetNode = new Node("planet");
	private final Node globeNode = new Node("globe");
	private final Node shipsNode = new Node("ships");
	private final Node widgets = new Node("planet-widgets");

	private final Mesh sphere = new FlatShadedMesh(new Icosphere(REFINEMENT, 1f));
	private final Mesh hull = new FlatShadedMesh(new ShipHull().faces());

	private Optional<PlanetWidget> planetWidget = Optional.empty();
	private Optional<ShipGroupsWidget> shipsWidget = Optional.empty();

	/**
	 * Call it before enabling this state, or while it is enabled to show something else.
	 */
	public void show(GalaxySnapshot galaxy, PlanetId id) {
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
			Geometry ship = new Geometry("ship group " + ships.get(i).id().value(), hull);
			ship.setMaterial(new LightingMaterial(assets, colours.of(Optional.of(ships.get(i).owner()))));
			ship.setLocalTransform(places.get(i));
			shipsNode.attachChild(ship);
		}

		planetWidget.ifPresent(widget -> widget.show(new PlanetFacts(planet)));
		shipsWidget.ifPresent(widget -> widget.show(new ShipGroupFacts(ships)));
	}

	@Override
	protected void initialize(Application app) {
		planetNode.attachChild(globeNode);
		planetNode.attachChild(shipsNode);

		Camera camera = app.getCamera();
		PlanetWidget planet = new PlanetWidget(() -> getState(GameSessionState.class).showMap());
		planet.addControl(new TopRightControl(camera));
		ShipGroupsWidget ships = new ShipGroupsWidget();
		ships.addControl(new TopLeftControl(camera));
		widgets.attachChild(planet);
		widgets.attachChild(ships);
		planetWidget = Optional.of(planet);
		shipsWidget = Optional.of(ships);
	}

	@Override
	protected void onEnable() {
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
