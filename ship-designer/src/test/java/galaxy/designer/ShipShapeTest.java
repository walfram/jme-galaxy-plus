package galaxy.designer;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import shared.jme.mesh.Face;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipShapeTest {
	private final Bridge bridge = new Bridge();

	@ParameterizedTest
	@ValueSource(ints = {6, 10, 14, 18})
	void should_close_the_body_and_the_collar(int sides) {
		ShipHull hull = hull(sides);
		assertClosed(hull.body());
		assertClosed(hull.collar());
	}

	/**
	 * Otherwise the engine would not draw them. The volume inside is negative if the faces look inwards.
	 */
	@Test
	void should_turn_the_faces_outwards() {
		ShipHull hull = hull(14);
		assertTrue(volume(hull.body()) > 0f);
		assertTrue(volume(hull.collar()) > 0f);
		assertTrue(volume(Stream.of(hull.nozzle(), hull.glow()).flatMap(List::stream).toList()) > 0f);
		bridge.roof().forEach(face -> assertTrue(face.normals().getFirst().y > 0f));
		Stream.of(bridge.tower(), bridge.windows()).flatMap(List::stream).forEach(face -> {
			Vector3f fromMiddle = face.points().getFirst().subtract(0f, 0f, -0.4f);
			assertTrue(face.normals().getFirst().dot(fromMiddle.setY(0f)) > 0f);
		});
	}

	@Test
	void should_be_two_long_with_the_bridge_at_the_rear() {
		ShipHull hull = hull(14);
		assertEquals(1f, points(hull.body()).map(point -> point.z).max(Float::compare).orElseThrow(), 0.001f);
		assertEquals(-1f, points(hull.nozzle()).map(point -> point.z).min(Float::compare).orElseThrow(), 0.001f);
		assertTrue(points(bridge.tower()).allMatch(point -> point.z < 0f));
	}

	@Test
	void should_have_no_broken_faces() {
		ShipHull hull = hull(14);
		Stream.of(hull.body(), hull.collar(), hull.nozzle(), hull.glow(), bridge.tower(), bridge.windows(), bridge.roof())
				.flatMap(List::stream).flatMap(face -> face.normals().stream())
				.forEach(normal -> assertEquals(1f, normal.length(), 0.01f));
	}

	@Test
	void should_refuse_a_section_without_a_flat_deck() {
		assertThrows(IllegalArgumentException.class, () -> new HullSection(12));
	}

	/**
	 * In a closed body, each edge is used once in each direction.
	 */
	private void assertClosed(List<Face> faces) {
		Set<List<Vector3f>> edges = new HashSet<>();
		faces.stream().map(Face::points).forEach(points -> {
			for (int i = 0; i < points.size(); i++) {
				Vector3f next = points.get(i % 3 == 2 ? i - 2 : i + 1);
				assertTrue(edges.add(List.of(points.get(i), next)), "two faces on the same side of an edge");
			}
		});
		edges.forEach(edge -> assertTrue(edges.contains(edge.reversed()), () -> "a hole at %s".formatted(edge)));
	}

	private float volume(List<Face> faces) {
		return (float) faces.stream().map(Face::points).mapToDouble(points -> {
			double sum = 0.0;
			for (int i = 0; i < points.size(); i += 3) {
				sum += points.get(i).dot(points.get(i + 1).cross(points.get(i + 2))) / 6.0;
			}
			return sum;
		}).sum();
	}

	private Stream<Vector3f> points(List<Face> faces) {
		return faces.stream().flatMap(face -> face.points().stream());
	}

	private ShipHull hull(int sides) {
		return new ShipHull(new HullSection(sides));
	}
}
