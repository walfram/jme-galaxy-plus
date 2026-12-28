package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * Where a camera is that circles around a planet or a ship in the middle of the scene.
 *
 * @param turn     around the vertical axis, in radians; at 0 the camera looks along -z
 * @param tilt     0 at the height of the equator, and up to almost a quarter turn above or below it, in radians
 * @param distance from the middle of the scene
 */
public record GlobeOrbit(float turn, float tilt, float distance) {
	// straight above there would be no direction that is up
	private static final float HIGHEST_TILT = 85f * FastMath.DEG_TO_RAD;
	private static final float FIRST_TILT = 25f * FastMath.DEG_TO_RAD;
	// outside the largest planet
	private static final float SHORTEST_DISTANCE = 9f;
	private static final float FIRST_DISTANCE = 20f;
	private static final float LONGEST_DISTANCE = 45f;

	public GlobeOrbit {
		tilt = FastMath.clamp(tilt, -HIGHEST_TILT, HIGHEST_TILT);
		distance = FastMath.clamp(distance, SHORTEST_DISTANCE, LONGEST_DISTANCE);
	}

	public GlobeOrbit() {
		this(0f, FIRST_TILT, FIRST_DISTANCE);
	}

	public Vector3f location() {
		return new Vector3f(
				FastMath.sin(turn) * FastMath.cos(tilt),
				FastMath.sin(tilt),
				FastMath.cos(turn) * FastMath.cos(tilt)
		).multLocal(distance);
	}

	public GlobeOrbit turned(float byTurn, float byTilt) {
		return new GlobeOrbit(turn + byTurn, tilt + byTilt, distance);
	}

	/**
	 * @param factor less than 1 to get closer
	 */
	public GlobeOrbit zoomed(float factor) {
		return new GlobeOrbit(turn, tilt, distance * factor);
	}
}
