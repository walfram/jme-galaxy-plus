package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.shape.Torus;
import shared.jme.material.UnshadedMaterial;

/**
 * Marks a planet or travelling ships on the map. Seen from far away it is larger than they need, so that it can still be found.
 */
public final class SelectionRing extends Geometry {
	private static final float THICKNESS = 0.06f;
	private static final float RADII = 1.5f;
	// about 12 pixels in a window 800 pixels high
	private static final float SMALLEST_PER_DISTANCE = 0.0125f;

	private final Camera camera;
	private float fitting = 1f;
	private float smallestPerDistance = SMALLEST_PER_DISTANCE;

	public SelectionRing(ColorRGBA colour, Camera camera, AssetManager assets) {
		super("selection", new Torus(48, 8, THICKNESS, 1f));
		this.camera = camera;
		setMaterial(new UnshadedMaterial(assets, colour));
		rotate(FastMath.HALF_PI, 0f, 0f);
	}

	public void surround(PlanetGeometry planet) {
		Vector3f middle = planet.getLocalTranslation();
		setLocalTranslation(middle);
		fitting = planet.radius() * RADII;
	}

	public void surround(FlightModel flight) {
		setLocalTranslation(flight.place());
		fitting = RADII;
		// travelling ships are larger from far away too
		smallestPerDistance = SMALLEST_PER_DISTANCE * RADII;
	}

	@Override
	public void updateLogicalState(float tpf) {
		super.updateLogicalState(tpf);
		float distance = camera.getLocation().distance(getWorldTranslation());
		setLocalScale(Math.max(fitting, distance * smallestPerDistance));
	}
}
