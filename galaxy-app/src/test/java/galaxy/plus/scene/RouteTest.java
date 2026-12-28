package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import galaxy.GalaxyMap;
import galaxy.planet.Coordinates;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RouteTest {
	private final GalaxyMap map = new GalaxyMap(100.0);

	@Test
	void should_go_straight() {
		Route route = new Route(map, new Coordinates(0, 0), new Coordinates(0, 20));

		assertEquals(List.of(new Route.Leg(new Coordinates(0, 0), new Coordinates(0, 20))), route.legs());
		assertTrue(route.direction().distance(new Vector3f(0f, 0f, -1f)) < 0.001f);
	}

	@Test
	void should_leave_on_one_side_and_come_back_on_the_other() {
		Route route = new Route(map, new Coordinates(40, 5), new Coordinates(-45, 5));

		assertEquals(List.of(
				new Route.Leg(new Coordinates(40, 5), new Coordinates(55, 5)),
				new Route.Leg(new Coordinates(-60, 5), new Coordinates(-45, 5))
		), route.legs());
		assertTrue(route.direction().distance(Vector3f.UNIT_X) < 0.001f);
	}
}
