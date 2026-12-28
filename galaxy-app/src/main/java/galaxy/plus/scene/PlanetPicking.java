package galaxy.plus.scene;

import com.jme3.input.InputManager;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Node;
import shared.jme.collision.CursorCollisions;

import java.util.Comparator;
import java.util.Optional;

/**
 * Finds the planet under the mouse. From far away planets are only a few pixels wide, so one close to the mouse counts too.
 *
 * @param planets holds a {@link PlanetGeometry} for each planet, and nothing else
 */
public record PlanetPicking(Node planets, InputManager input, Camera camera) {
	private static final float REACH_PIXELS = 12f;

	public Optional<PlanetGeometry> planet() {
		return hit().or(this::closest);
	}

	private Optional<PlanetGeometry> hit() {
		return new CursorCollisions(planets, input, camera).collisions().map(collision -> (PlanetGeometry) collision.getGeometry());
	}

	private Optional<PlanetGeometry> closest() {
		return planets.getChildren().stream()
				.map(PlanetGeometry.class::cast)
				.filter(planet -> pixelsAway(planet) <= REACH_PIXELS)
				.min(Comparator.comparingDouble(this::pixelsAway));
	}

	private float pixelsAway(PlanetGeometry planet) {
		Vector3f seen = camera.getScreenCoordinates(planet.getWorldTranslation());
		// more than 1 is behind the camera
		return seen.z > 1f ? Float.POSITIVE_INFINITY : new Vector2f(seen.x, seen.y).distance(input.getCursorPosition());
	}
}
