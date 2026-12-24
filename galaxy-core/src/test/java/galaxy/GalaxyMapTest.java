package galaxy;

import galaxy.planet.Coordinates;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GalaxyMapTest {

	private final GalaxyMap map = new GalaxyMap(100.0);

	@Test
	void should_measure_straight_distance() {
		assertEquals(5.0, map.distance(new Coordinates(1.0, 1.0), new Coordinates(4.0, 5.0)), 1e-9);
	}

	@Test
	void should_measure_the_shorter_way_across_the_edges() {
		assertEquals(5.0, map.distance(new Coordinates(-49.0, 48.0), new Coordinates(48.0, -48.0)), 1e-9);
	}

	@Test
	void should_measure_the_same_distance_from_corner_based_coordinates() {
		// OpenGS counts from 0 to the size
		assertEquals(20.0, map.distance(new Coordinates(90.0, 0.0), new Coordinates(10.0, 0.0)), 1e-9);
	}

	@Test
	void should_travel_towards_a_point() {
		assertCoordinates(4.0, 5.0, map.towards(new Coordinates(1.0, 1.0), new Coordinates(7.0, 9.0), 5.0));
	}

	@Test
	void should_come_back_at_the_opposite_edge() {
		assertCoordinates(-45.0, 0.0, map.towards(new Coordinates(45.0, 0.0), new Coordinates(-40.0, 0.0), 10.0));
	}

	@Test
	void should_refuse_a_size_that_is_not_positive() {
		assertThrows(IllegalArgumentException.class, () -> new GalaxyMap(0.0));
		assertThrows(IllegalArgumentException.class, () -> new GalaxyMap(Double.NaN));
	}

	private void assertCoordinates(double x, double y, Coordinates actual) {
		assertEquals(x, actual.x(), 1e-9);
		assertEquals(y, actual.y(), 1e-9);
	}

}
