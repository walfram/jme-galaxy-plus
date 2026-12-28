package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import org.junit.jupiter.api.Test;
import shared.jme.mesh.Face;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipHullTest {

	/**
	 * Otherwise the engine would not draw them.
	 */
	@Test
	void should_turn_all_faces_outwards() {
		for (Face face : new ShipHull().faces()) {
			for (int i = 0; i < face.points().size(); i++) {
				Vector3f point = face.points().get(i);
				Vector3f normal = face.normals().get(i);
				// the hull bulges, so its middle is behind every face
				assertTrue(normal.dot(point) > 0f, () -> "%s faces inwards".formatted(face));
			}
		}
	}
}
