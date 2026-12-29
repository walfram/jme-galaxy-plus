package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import galaxy.plus.snapshot.PlanetSnapshot;
import shared.jme.material.LightingMaterial;

/**
 * A planet seen from close up, in the middle of the scene. Larger planets look larger.
 */
public final class PlanetGlobe extends Geometry {
	private static final float SMALLEST_RADIUS = 3f;
	private static final float RADIUS_PER_SIZE = 0.001f;

	private final float radius;

	/**
	 * @param sphere with radius 1
	 */
	public PlanetGlobe(PlanetSnapshot planet, Mesh sphere, ColorRGBA colour, AssetManager assets) {
		super("globe", sphere);
		this.radius = SMALLEST_RADIUS + RADIUS_PER_SIZE * (float) planet.apparentSize();
		setMaterial(new LightingMaterial(assets, colour));
		setLocalScale(radius);
	}

	public float radius() {
		return radius;
	}
}
