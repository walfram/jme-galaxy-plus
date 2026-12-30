package galaxy.plus.game.map;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import galaxy.planet.Coordinates;
import galaxy.plus.scene.CameraOrbit;
import galaxy.plus.scene.GroundPoint;
import galaxy.plus.scene.MapPosition;
import galaxy.plus.snapshot.GalaxySnapshot;

/**
 * The camera over the map. It can be moved, turned, tilted and zoomed.
 */
public final class StrategicCameraState extends BaseAppState {
	private static final float FIELD_OF_VIEW = 45f;
	private static final float NEAR = 1f;
	private static final float FAR = 5000f;
	private static final float RADIANS_PER_PIXEL = 0.005f;
	private static final float ZOOM_PER_STEP = 0.85f;

	private CameraOrbit orbit;

	/**
	 * Starts at the player's home planet.
	 */
	public StrategicCameraState(GalaxySnapshot galaxy) {
		this.orbit = new CameraOrbit(
				galaxy.home().map(home -> new MapPosition(home.coordinates()).vector()).orElse(Vector3f.ZERO),
				(float) galaxy.mapSize());
	}

	/**
	 * Brings a place to the middle of the window.
	 */
	public void lookAt(Coordinates place) {
		look(orbit.around(new MapPosition(place).vector()));
	}

	/**
	 * Moves the map with the mouse, so that the place under it stays there.
	 */
	public void drag(Vector2f from, Vector2f to) {
		Vector3f moved = ground(from).subtract(ground(to));
		look(orbit.moved(moved));
	}

	/**
	 * Turns and tilts the map around the middle of the window.
	 *
	 * @param pixels how far the mouse has moved
	 */
	public void rotate(Vector2f pixels) {
		look(orbit.turned(-pixels.x * RADIANS_PER_PIXEL, -pixels.y * RADIANS_PER_PIXEL));
	}

	/**
	 * The place under the mouse stays there.
	 *
	 * @param steps of the mouse wheel; more than 0 to get closer
	 */
	public void zoom(double steps, Vector2f cursor) {
		Vector3f before = ground(cursor);
		look(orbit.zoomed((float) Math.pow(ZOOM_PER_STEP, steps)));
		look(orbit.moved(before.subtract(ground(cursor))));
	}

	private Vector3f ground(Vector2f cursor) {
		return new GroundPoint(getApplication().getCamera(), cursor).vector();
	}

	private void look(CameraOrbit next) {
		orbit = next;
		Camera camera = getApplication().getCamera();
		camera.setLocation(orbit.location());
		camera.lookAt(orbit.target(), Vector3f.UNIT_Y);
	}

	@Override
	protected void initialize(Application app) {
		// the camera belongs to the engine
	}

	@Override
	protected void onEnable() {
		Camera camera = getApplication().getCamera();
		camera.setFrustumPerspective(FIELD_OF_VIEW, (float) camera.getWidth() / camera.getHeight(), NEAR, FAR);
		look(orbit);
	}

	@Override
	protected void onDisable() {
		// the next view places the camera itself
	}

	@Override
	protected void cleanup(Application app) {
		// the camera belongs to the engine
	}
}
