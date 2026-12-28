package galaxy.plus.scene;

import com.jme3.math.Transform;
import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipOrbitTest {

	@Test
	void should_have_a_place_for_every_ship() {
		ShipOrbit orbit = new ShipOrbit(4f);
		assertTrue(orbit.places(0).isEmpty());
		assertEquals(1, orbit.places(1).size());
		assertEquals(200, orbit.places(200).size());
	}

	@Test
	void should_keep_ships_apart_and_out_of_the_planet() {
		List<Transform> places = new ShipOrbit(4f).places(60);
		for (Transform place : places) {
			assertTrue(place.getTranslation().length() > 5f);
			// a hull is 0.6 wide, and ships on different circles lie side by side
			assertTrue(places.stream().filter(other -> other != place)
					.allMatch(other -> other.getTranslation().distance(place.getTranslation()) > 1.4f));
		}
	}

	@Test
	void should_look_along_the_circle() {
		for (Transform place : new ShipOrbit(4f).places(7)) {
			Vector3f nose = place.getRotation().mult(Vector3f.UNIT_Z);
			assertEquals(0f, nose.dot(place.getTranslation()), 0.001f);
		}
	}
}
