package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CameraOrbitTest {
	private final CameraOrbit orbit = new CameraOrbit(new Vector3f(10f, 0f, 20f), 200f);

	@Test
	void should_keep_its_distance_while_it_turns() {
		CameraOrbit turned = orbit.turned(FastMath.HALF_PI, 0.1f);

		assertEquals(100f, turned.location().distance(orbit.target()), 0.01f);
		assertEquals(orbit.target(), turned.target());
		// it was south of the target, and is east of it now
		assertEquals(10f, orbit.location().x, 0.01f);
		assertEquals(20f, turned.location().z, 0.01f);
	}

	@Test
	void should_neither_reach_the_horizon_nor_the_zenith() {
		assertEquals(50f, orbit.turned(0f, -9f).location().y, 0.01f);
		assertEquals(89f * FastMath.DEG_TO_RAD, orbit.turned(0f, 9f).tilt());
	}

	@Test
	void should_stay_over_the_map() {
		assertEquals(new Vector3f(100f, 0f, -100f), orbit.moved(new Vector3f(500f, 5f, -500f)).target());
	}

	@Test
	void should_limit_the_distance() {
		assertEquals(50f, orbit.zoomed(0.5f).distance());
		assertEquals(10f, orbit.zoomed(0.001f).distance());
		assertEquals(300f, orbit.zoomed(1000f).distance());
	}
}
