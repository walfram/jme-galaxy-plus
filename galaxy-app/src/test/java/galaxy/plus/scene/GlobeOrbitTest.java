package galaxy.plus.scene;

import com.jme3.math.FastMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobeOrbitTest {
	private final GlobeOrbit orbit = new GlobeOrbit();

	@Test
	void should_keep_its_distance_while_it_turns() {
		assertEquals(orbit.distance(), orbit.turned(2f, 0.5f).location().length(), 0.01f);
	}

	@Test
	void should_see_the_planet_from_below_but_not_go_over_the_poles() {
		assertTrue(orbit.turned(0f, -1f).location().y < 0f);
		assertEquals(85f * FastMath.DEG_TO_RAD, orbit.turned(0f, 9f).tilt());
		assertEquals(-85f * FastMath.DEG_TO_RAD, orbit.turned(0f, -9f).tilt());
	}

	@Test
	void should_limit_the_distance() {
		assertEquals(9f, orbit.zoomed(0.01f).distance());
		assertEquals(45f, orbit.zoomed(100f).distance());
	}
}
