package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipType;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;
import shared.jme.mesh.Face;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipHullTest {
	private static final int FACES_PER_BARREL = 6 * 5;

	private final ShipHull drone = hull(1.0, 0, 0.0, 0.0, 0.0);
	private final ShipHull cruiser = hull(49.5, 2, 20.0, 18.5, 1.0);
	private final ShipHull transport = hull(62.1, 0, 0.0, 0.0, 36.9);
	private final ShipHull nothing = hull(0.0, 0, 0.0, 0.0, 0.0);

	/**
	 * Otherwise the engine would not draw them.
	 */
	@Test
	void should_turn_the_faces_of_the_hull_outwards() {
		Stream.of(drone, cruiser, transport, nothing).flatMap(hull -> hull.body().stream()).forEach(face -> {
			for (int i = 0; i < face.points().size(); i++) {
				Vector3f point = face.points().get(i);
				Vector3f normal = face.normals().get(i);
				Vector3f fromAxis = new Vector3f(point.x, point.y, 0f);
				// the ends point along the axis
				assertTrue(normal.dot(fromAxis) > 0f || normal.z * point.z > 0f, () -> "%s faces inwards".formatted(face));
			}
		});
	}

	@Test
	void should_only_have_the_parts_of_the_design() {
		assertTrue(drone.barrels().isEmpty() && drone.collars().isEmpty());
		assertTrue(nothing.nozzle().isEmpty());
		assertEquals(2 * FACES_PER_BARREL, cruiser.barrels().size());
		assertTrue(!cruiser.collars().isEmpty() && !cruiser.nozzle().isEmpty());
		assertTrue(hull(1.0, 3, 0.0, 0.0, 0.0).barrels().isEmpty());
	}

	@Test
	void should_show_as_many_guns_as_fit() {
		assertEquals(25 * FACES_PER_BARREL, hull(1.0, 25, 1.0, 0.0, 0.0).barrels().size());
		assertEquals(40 * FACES_PER_BARREL, hull(99.0, 147, 1.0, 24.0, 1.0).barrels().size());
	}

	@Test
	void should_be_longer_for_more_mass_and_thicker_for_more_cargo() {
		assertTrue(cruiser.length() > drone.length());
		assertEquals(13f, hull(999999.0, 0, 0.0, 0.0, 0.0).length());
		assertTrue(thickness(transport.body()) > thickness(cruiser.body()));
	}

	@Test
	void should_have_no_broken_faces() {
		Stream.of(drone, cruiser, transport, nothing, hull(1.0, 200, 999999.0, 999999.0, 0.0))
				.flatMap(hull -> Stream.of(hull.body(), hull.nozzle(), hull.collars(), hull.barrels()))
				.flatMap(List::stream).flatMap(face -> face.normals().stream())
				.forEach(normal -> assertEquals(1f, normal.length(), 0.01f));
	}

	private float thickness(List<Face> faces) {
		return (float) faces.stream().flatMap(face -> face.points().stream()).mapToDouble(point -> point.y).max().orElseThrow();
	}

	private ShipHull hull(double engines, int guns, double caliber, double shields, double cargo) {
		return new ShipHull(new ShipType("Test", new Engines(engines), new Weapons(guns, caliber), new Shields(shields), new CargoBay(cargo)));
	}
}
