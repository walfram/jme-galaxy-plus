package galaxy.designer;

import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppState;
import com.jme3.input.ChaseCamera;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.queue.RenderQueue;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import jme3utilities.debug.AxesVisualizer;
import shared.jme.debug.DebugGrid;

/**
 * Shows the prototype ship from all sides, on a grid of world units. Dragging with a mouse button turns the view, the wheel zooms, and Escape
 * closes the program.
 */
public final class ShipDesignerApp extends SimpleApplication {
	private static final ColorRGBA SPACE = new ColorRGBA().setAsSrgb(0.09f, 0.11f, 0.16f, 1f);

	private static final float FIELD_OF_VIEW = 45f;
	// the ship is only 2 long, and the engine would cut off what is nearer than 1
	private static final float NEAREST = 0.05f;
	// beyond the corners of the grid
	private static final float FARTHEST = 400f;

	// darker than the arrows, or the blue one could not be seen on it
	private static final ColorRGBA GRID = new ColorRGBA().setAsSrgb(0.24f, 0.31f, 0.43f, 1f);
	// from the middle to each side
	private static final int GRID_EXTENT = 256;
	private static final int GRID_CELL = 16;
	// cells of 1 everywhere would melt into a solid band at the horizon
	private static final int FINE_GRID_EXTENT = 16;
	private static final int FINE_GRID_CELL = 1;
	// the ship reaches 1 from the middle, so the arrows stick out of it
	private static final float AXIS_LENGTH = 2f;

	// just outside the bow
	private static final float SHORTEST_DISTANCE = 1.2f;
	private static final float FIRST_DISTANCE = 2.5f;
	private static final float LONGEST_DISTANCE = 12f;
	private static final float ZOOM_PER_STEP = 0.3f;
	// half a turn for about 640 pixels
	private static final float ROTATION_SPEED = 5f;

	private static final float FIRST_TURN = 40f * FastMath.DEG_TO_RAD;
	private static final float FIRST_TILT = 25f * FastMath.DEG_TO_RAD;
	// straight above there would be no direction that is up
	private static final float HIGHEST_TILT = 89f * FastMath.DEG_TO_RAD;

	public static void main(String[] args) {
		AppSettings settings = new AppSettings(true);
		settings.setTitle("Ship Designer");
		settings.setResolution(1280, 800);
		settings.setResizable(true);
		settings.setSamples(4);

		ShipDesignerApp app = new ShipDesignerApp();
		app.setSettings(settings);
		app.setShowSettings(false);
		app.start();
	}

	public ShipDesignerApp() {
		// without the engine's own camera control and statistics
		super(new AppState[0]);
	}

	@Override
	public void simpleInitApp() {
		viewPort.setBackgroundColor(SPACE);
		ShipModel ship = new ShipModel(assetManager);
		rootNode.attachChild(ship);
		rootNode.attachChild(worldUnits());
		light();
		circleAround(ship);
	}

	/**
	 * A grid in the xz plane, and arrows along the axes: x is red, y is green and z is blue.
	 */
	private Node worldUnits() {
		Node units = new Node("world-units");
		addGrid(units, GRID_EXTENT, GRID_CELL);
		addGrid(units, FINE_GRID_EXTENT, FINE_GRID_CELL);

		AxesVisualizer axes = new AxesVisualizer(assetManager, AXIS_LENGTH, 1f);
		// the hull hides what is inside it
		axes.setDepthTest(true);
		units.addControl(axes);
		axes.setEnabled(true);
		return units;
	}

	private void addGrid(Node units, int extent, int cell) {
		int lines = 2 * extent / cell + 1;
		// the grid takes half the size of a cell
		Geometry grid = new DebugGrid(assetManager, cell / 2f, lines).attachTo(units);
		grid.getMaterial().setColor("Color", GRID);
		// behind everything else, because the arrows lie exactly on its lines
		grid.setQueueBucket(RenderQueue.Bucket.Sky);
	}

	/**
	 * A weaker light from below shows the keel too.
	 */
	private void light() {
		rootNode.addLight(new DirectionalLight(new Vector3f(0.2f, -1f, -0.45f).normalizeLocal(), ColorRGBA.White));
		rootNode.addLight(new DirectionalLight(new Vector3f(-0.5f, 1f, 0.3f).normalizeLocal(), ColorRGBA.White.mult(0.25f)));
		rootNode.addLight(new AmbientLight(ColorRGBA.White.mult(0.15f)));
	}

	private void circleAround(Spatial ship) {
		cam.setFrustumPerspective(FIELD_OF_VIEW, (float) cam.getWidth() / cam.getHeight(), NEAREST, FARTHEST);

		ChaseCamera orbit = new ChaseCamera(cam, ship, inputManager);
		orbit.setRotationSpeed(ROTATION_SPEED);
		// the ship follows the mouse, as in the game
		orbit.setInvertVerticalAxis(true);
		// the same limit below the ship at any distance
		orbit.setDownRotateOnCloseViewOnly(false);
		orbit.setMinVerticalRotation(-HIGHEST_TILT);
		orbit.setMaxVerticalRotation(HIGHEST_TILT);
		orbit.setMinDistance(SHORTEST_DISTANCE);
		orbit.setMaxDistance(LONGEST_DISTANCE);
		orbit.setZoomSensitivity(ZOOM_PER_STEP);
		orbit.setDefaultDistance(FIRST_DISTANCE);
		orbit.setDefaultHorizontalRotation(FIRST_TURN);
		orbit.setDefaultVerticalRotation(FIRST_TILT);
	}
}
