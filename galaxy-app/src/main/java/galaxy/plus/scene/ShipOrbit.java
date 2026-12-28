package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Transform;
import com.jme3.math.Vector3f;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Where ships are around a planet: side by side on a circle in the xz plane, and on wider circles when there are many.
 *
 * @param radius of the planet
 */
public record ShipOrbit(float radius) {
	private static final float HEIGHT = 2.5f;
	private static final float BETWEEN_CIRCLES = 1.5f;
	private static final float ROOM = 3f;

	/**
	 * One place for each ship, which looks along its circle.
	 */
	public List<Transform> places(int ships) {
		return places(ships, radius + HEIGHT);
	}

	private List<Transform> places(int ships, float circle) {
		int here = Math.min(ships, (int) (FastMath.TWO_PI * circle / ROOM));
		List<Transform> places = IntStream.range(0, here).mapToObj(i -> place(circle, FastMath.TWO_PI * i / here)).toList();
		if (here == ships) {
			return places;
		}
		return Stream.concat(places.stream(), places(ships - here, circle + BETWEEN_CIRCLES).stream()).toList();
	}

	private Transform place(float circle, float angle) {
		return new Transform(
				new Vector3f(circle * FastMath.cos(angle), 0f, circle * FastMath.sin(angle)),
				new Quaternion().fromAngleAxis(-angle, Vector3f.UNIT_Y));
	}
}
