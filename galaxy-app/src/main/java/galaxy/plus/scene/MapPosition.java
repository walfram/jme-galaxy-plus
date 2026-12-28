package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import galaxy.planet.Coordinates;

/**
 * Where a place of the map is in the 3D scene.
 */
public record MapPosition(Coordinates place) {

	public Vector3f vector() {
		return new Vector3f((float) place.x(), 0f, (float) -place.y());
	}
}
