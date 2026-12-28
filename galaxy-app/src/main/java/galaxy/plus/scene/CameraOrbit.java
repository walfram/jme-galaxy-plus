package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

/**
 * Where a camera is that circles around a place in the xz plane.
 *
 * @param target   the place it looks at, not outside the map
 * @param turn     around the vertical axis, in radians; at 0 the camera looks along -z
 * @param tilt     0 at the horizon and a quarter turn straight down, in radians
 * @param distance from the target
 * @param mapSize  length of each side of the map
 */
public record CameraOrbit(Vector3f target, float turn, float tilt, float distance, float mapSize) {
	// flat enough to look into the distance, but the horizon stays out of view, so that every point of the window shows a place
	private static final float LOWEST_TILT = 30f * FastMath.DEG_TO_RAD;
	// straight down there would be no direction that is up
	private static final float HIGHEST_TILT = 89f * FastMath.DEG_TO_RAD;
	private static final float FIRST_TILT = 50f * FastMath.DEG_TO_RAD;
	private static final float SHORTEST_DISTANCE = 10f;
	private static final float FIRST_DISTANCE = 100f;
	private static final float MAPS_IN_VIEW = 1.5f;

	public CameraOrbit {
		target = new Vector3f(
				FastMath.clamp(target.x, -mapSize / 2f, mapSize / 2f),
				0f,
				FastMath.clamp(target.z, -mapSize / 2f, mapSize / 2f));
		tilt = FastMath.clamp(tilt, LOWEST_TILT, HIGHEST_TILT);
		distance = FastMath.clamp(distance, SHORTEST_DISTANCE, MAPS_IN_VIEW * mapSize);
	}

	public CameraOrbit(Vector3f target, float mapSize) {
		this(target, 0f, FIRST_TILT, FIRST_DISTANCE, mapSize);
	}

	public Vector3f location() {
		return new Vector3f(
				FastMath.sin(turn) * FastMath.cos(tilt),
				FastMath.sin(tilt),
				FastMath.cos(turn) * FastMath.cos(tilt)
		).multLocal(distance).addLocal(target);
	}

	/**
	 * Looks at another place from the same side and distance.
	 */
	public CameraOrbit around(Vector3f place) {
		return new CameraOrbit(place, turn, tilt, distance, mapSize);
	}

	public CameraOrbit moved(Vector3f way) {
		return new CameraOrbit(target.add(way), turn, tilt, distance, mapSize);
	}

	public CameraOrbit turned(float byTurn, float byTilt) {
		return new CameraOrbit(target, turn + byTurn, tilt + byTilt, distance, mapSize);
	}

	/**
	 * @param factor less than 1 to get closer
	 */
	public CameraOrbit zoomed(float factor) {
		return new CameraOrbit(target, turn, tilt, distance * factor, mapSize);
	}
}
