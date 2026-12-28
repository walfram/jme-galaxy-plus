package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Line;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.ShipGroupId;
import shared.jme.material.UnshadedMaterial;

/**
 * Ships on their way over the map, and a line to where they go. Ships that only leave when the turn ends have just the
 * line. Seen from far away the ship is larger than it should be, so that it can still be found.
 */
public final class FlightModel extends Node {
	// about 24 pixels long in a window 800 pixels high
	private static final float SMALLEST_PER_DISTANCE = 0.0125f;

	private final ShipGroupId group;
	private final ShipModel ship;
	private final Camera camera;

	public FlightModel(ShipGroupSnapshot group, Route route, ColorRGBA colour, Camera camera, AssetManager assets) {
		super("flight");
		this.group = group.id();
		this.camera = camera;
		this.ship = new ShipModel("travelling ship", group.design(), colour, assets);
		ship.setLocalTranslation(new MapPosition(group.place()).vector());
		ship.getLocalRotation().lookAt(route.direction(), Vector3f.UNIT_Y);
		if (group.planet().isEmpty()) {
			attachChild(ship);
		}
		route.legs().forEach(leg -> {
			Geometry line = new Geometry("route", new Line(leg.start(), leg.end()));
			line.setMaterial(new UnshadedMaterial(assets, colour));
			attachChild(line);
		});
	}

	public boolean isOf(ShipGroupId id) {
		return group.equals(id);
	}

	/**
	 * Where the ships are now.
	 */
	public Vector3f place() {
		return ship.getLocalTranslation();
	}

	@Override
	public void updateLogicalState(float tpf) {
		super.updateLogicalState(tpf);
		float distance = camera.getLocation().distance(ship.getWorldTranslation());
		ship.setLocalScale(Math.max(1f, distance * SMALLEST_PER_DISTANCE));
	}
}
