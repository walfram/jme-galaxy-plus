package galaxy.plus.game.closeup;

import com.jme3.app.Application;
import com.jme3.app.state.BaseAppState;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import galaxy.plus.scene.GlobeOrbit;

/**
 * The camera around a planet or a ship design. It can be turned, tilted and zoomed, and starts anew each time. Its field of view
 * is that of the map.
 */
public final class CloseUpCameraState extends BaseAppState {
	private static final float RADIANS_PER_PIXEL = 0.005f;
	private static final float ZOOM_PER_STEP = 0.85f;

	private GlobeOrbit orbit = new GlobeOrbit();

	/**
	 * @param pixels how far the mouse has moved
	 */
	public void rotate(Vector2f pixels) {
		look(orbit.turned(-pixels.x * RADIANS_PER_PIXEL, -pixels.y * RADIANS_PER_PIXEL));
	}

	/**
	 * @param steps of the mouse wheel; more than 0 to get closer
	 */
	public void zoom(double steps) {
		look(orbit.zoomed((float) Math.pow(ZOOM_PER_STEP, steps)));
	}

	private void look(GlobeOrbit next) {
		orbit = next;
		Camera camera = getApplication().getCamera();
		camera.setLocation(orbit.location());
		camera.lookAt(Vector3f.ZERO, Vector3f.UNIT_Y);
	}

	@Override
	protected void initialize(Application app) {
		// the camera belongs to the engine
	}

	@Override
	protected void onEnable() {
		look(new GlobeOrbit());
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
