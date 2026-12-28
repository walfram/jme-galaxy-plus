package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import galaxy.plus.snapshot.PlanetSnapshot;
import shared.jme.material.LightingMaterial;

/**
 * A planet on the map, larger for a larger planet.
 */
public final class PlanetGeometry extends Geometry {
	private static final float SMALLEST_RADIUS = 1f;
	private static final float RADIUS_PER_SIZE = 0.001f;

	private final PlanetSnapshot planet;

	/**
	 * @param sphere with radius 1
	 */
	public PlanetGeometry(PlanetSnapshot planet, Mesh sphere, ColorRGBA colour, AssetManager assets) {
		super("planet " + planet.id().value(), sphere);
		this.planet = planet;
		setMaterial(new LightingMaterial(assets, colour));
		setLocalTranslation(new MapPosition(planet.coordinates()).vector());
		setLocalScale(radius());
	}

	public PlanetSnapshot planet() {
		return planet;
	}

	public float radius() {
		return SMALLEST_RADIUS + RADIUS_PER_SIZE * (float) planet.size();
	}
}
