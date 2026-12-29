package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Mesh;
import galaxy.plus.snapshot.PlanetSnapshot;
import shared.jme.material.LightingMaterial;
import shared.jme.material.UnshadedMaterial;

/**
 * A planet on the map, larger for a larger planet. One that the player can't see is only an outline.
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
		setMaterial(planet.isIdentified() ? new LightingMaterial(assets, colour) : outline(colour, assets));
		setLocalTranslation(new MapPosition(planet.coordinates()).vector());
		setLocalScale(radius());
	}

	public PlanetSnapshot planet() {
		return planet;
	}

	public float radius() {
		return SMALLEST_RADIUS + RADIUS_PER_SIZE * (float) planet.apparentSize();
	}

	private Material outline(ColorRGBA colour, AssetManager assets) {
		Material material = new UnshadedMaterial(assets, colour);
		material.getAdditionalRenderState().setWireframe(true);
		return material;
	}
}
