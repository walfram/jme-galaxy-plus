package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Cylinder;
import com.jme3.scene.shape.Line;
import shared.jme.material.UnshadedMaterial;

/**
 * A cargo route on the map: a line with an arrow that says where the goods go. Seen from far away the arrow is larger
 * than from nearby, so that it can still be found.
 */
public final class RouteModel extends Node {
	private static final ColorRGBA ACTIVE = new ColorRGBA().setAsSrgb(0.95f, 0.85f, 0.55f, 1f);
	private static final ColorRGBA WAITING = new ColorRGBA().setAsSrgb(0.45f, 0.42f, 0.32f, 1f);
	// not in the middle, so that it isn't hidden by the one of the way back
	private static final float ARROW_PLACE = 0.6f;
	private static final float SIZE_PER_DISTANCE = 0.009f;

	private final Geometry arrow = new Geometry("arrow", new Cylinder(2, 8, 0.01f, 1f, 3f, true, false));
	private final Camera camera;

	/**
	 * @param isActive whether ships can go there now
	 */
	public RouteModel(MapPath path, boolean isActive, Camera camera, AssetManager assets) {
		super("cargo route");
		this.camera = camera;
		Material material = new UnshadedMaterial(assets, isActive ? ACTIVE : WAITING);
		path.legs().forEach(leg -> {
			Geometry line = new Geometry("cargo line", new Line(leg.start(), leg.end()));
			line.setMaterial(material);
			attachChild(line);
		});
		MapPath.Leg first = path.legs().getFirst();
		arrow.setMaterial(material);
		arrow.setLocalTranslation(first.start().interpolateLocal(first.end(), ARROW_PLACE));
		arrow.getLocalRotation().lookAt(path.direction(), Vector3f.UNIT_Y);
		attachChild(arrow);
	}

	@Override
	public void updateLogicalState(float tpf) {
		super.updateLogicalState(tpf);
		arrow.setLocalScale(camera.getLocation().distance(arrow.getWorldTranslation()) * SIZE_PER_DISTANCE);
	}
}
