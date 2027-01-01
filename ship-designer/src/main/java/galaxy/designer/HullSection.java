package galaxy.designer;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;

import java.util.List;
import java.util.stream.IntStream;

/**
 * What the hull looks like when it is cut across: wide and low, with leaning sides that meet in an edge.
 *
 * @param sides 10, 14, 18 and so on, so that there is an edge at the left and right, and a flat deck and keel
 */
record HullSection(int sides) {
	/**
	 * From the middle to the deck where the hull is thickest.
	 */
	static final float HALF_HEIGHT = 0.11f;
	private static final float HALF_WIDTH = 0.2f;

	// 0 is an ellipse, and 1 a hexagon with a flat deck
	private static final float ANGULAR = 0.8f;
	private static final float LEAN = 0.56f;

	HullSection {
		if (sides < 6 || sides % 4 != 2) {
			throw new IllegalArgumentException("A hull can't have %d sides".formatted(sides));
		}
	}

	/**
	 * @param z    where along the ship
	 * @param size 1 where the hull is thickest
	 */
	List<Vector3f> at(float z, float size) {
		return IntStream.range(0, sides).mapToObj(i -> corner(FastMath.TWO_PI * i / sides, z, size)).toList();
	}

	private Vector3f corner(float angle, float z, float size) {
		float x = FastMath.cos(angle);
		float y = FastMath.sin(angle);
		float distance = size * FastMath.interpolateLinear(ANGULAR, 1f, hexagon(Math.abs(x), Math.abs(y)));
		return new Vector3f(x * HALF_WIDTH * distance, y * HALF_HEIGHT * distance, z);
	}

	/**
	 * How far the hexagon is from the middle in one direction.
	 */
	private float hexagon(float x, float y) {
		return 1f / Math.max(y, x + LEAN * y);
	}
}
