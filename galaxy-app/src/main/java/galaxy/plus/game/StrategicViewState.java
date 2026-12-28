package galaxy.plus.game;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Mesh;
import com.jme3.scene.Node;
import galaxy.planet.PlanetId;
import galaxy.plus.scene.PlanetGeometry;
import galaxy.plus.scene.PlanetPicking;
import galaxy.plus.scene.RaceColours;
import galaxy.plus.scene.SelectionRing;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.PlanetSnapshot;
import jme3utilities.mesh.Icosphere;

import java.util.Optional;

/**
 * The map of the galaxy: its planets in the xz plane, and a ring around the one the player looks at.
 */
public final class StrategicViewState extends BaseAppState {
	private static final int REFINEMENT = 2;

	private final Mesh sphere = new Icosphere(REFINEMENT, 1f);
	private final Node galaxyNode = new Node("galaxy");
	private final Node planetsNode = new Node("planets");
	private final Node marksNode = new Node("marks");
	private GalaxySnapshot galaxy;

	public StrategicViewState(GalaxySnapshot galaxy) {
		this.galaxy = galaxy;
	}

	/**
	 * Shows the galaxy as it is after a turn. The ring stays, because planets don't move.
	 */
	public void show(GalaxySnapshot next) {
		galaxy = next;
		planetsNode.detachAllChildren();
		RaceColours colours = new RaceColours(galaxy.races());
		galaxy.planets().forEach(planet -> planetsNode.attachChild(
				new PlanetGeometry(planet, sphere, colours.of(planet.owner()), getApplication().getAssetManager())));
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
		planetsNode.getChildren().stream()
				.map(PlanetGeometry.class::cast)
				.filter(geometry -> geometry.planet().id().equals(id))
				.forEach(geometry -> {
					SelectionRing ring = new SelectionRing(ColorRGBA.White, getApplication().getCamera(), getApplication().getAssetManager());
					ring.surround(geometry);
					marksNode.attachChild(ring);
				});
	}

	public void unmark() {
		marksNode.detachAllChildren();
	}

	@Override
	protected void initialize(Application app) {
		show(galaxy);
		galaxyNode.attachChild(planetsNode);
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
