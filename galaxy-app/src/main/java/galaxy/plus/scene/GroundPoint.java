package galaxy.plus.scene;

import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;

/**
 * The place in the xz plane that is seen at a point of the window. The camera must look down at that point.
 */
public record GroundPoint(Camera camera, Vector2f cursor) {

	public Vector3f vector() {
		Vector3f near = camera.getWorldCoordinates(cursor, 0f);
		Vector3f direction = camera.getWorldCoordinates(cursor, 1f).subtract(near);
		return near.add(direction.mult(-near.y / direction.y));
	}
}
