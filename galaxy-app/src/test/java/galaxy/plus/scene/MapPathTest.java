package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import galaxy.GalaxyMap;
import galaxy.planet.Coordinates;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapPathTest {
	private final GalaxyMap map = new GalaxyMap(100.0);

	@Test
	void should_go_straight() {
		MapPath path = new MapPath(map, new Coordinates(0, 0), new Coordinates(0, 20));

		assertEquals(List.of(new MapPath.Leg(new Coordinates(0, 0), new Coordinates(0, 20))), path.legs());
		assertTrue(path.direction().distance(new Vector3f(0f, 0f, -1f)) < 0.001f);
	}

	@Test
	void should_leave_on_one_side_and_come_back_on_the_other() {
		MapPath path = new MapPath(map, new Coordinates(40, 5), new Coordinates(-45, 5));

		assertEquals(List.of(
				new MapPath.Leg(new Coordinates(40, 5), new Coordinates(55, 5)),
				new MapPath.Leg(new Coordinates(-60, 5), new Coordinates(-45, 5))
		), path.legs());
		assertTrue(path.direction().distance(Vector3f.UNIT_X) < 0.001f);
	}
}
