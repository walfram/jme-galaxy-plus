package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.renderer.Camera;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.shape.Line;
import galaxy.planet.Coordinates;
import galaxy.plus.snapshot.ApproachRow;
import jme3utilities.mesh.Octasphere;
import shared.jme.material.UnshadedMaterial;

import java.util.List;

/**
 * Something between planets that the player can't identify: a grey diamond, and a line to where it goes if that is a
 * planet of the player. It looks equally large from everywhere.
 */
public final class UnknownShipsModel extends Node {
	private static final ColorRGBA COLOUR = new ColorRGBA().setAsSrgb(0.75f, 0.78f, 0.82f, 1f);
	private static final float SIZE_PER_DISTANCE = 0.008f;

	private final Geometry marker = new Geometry("unknown ships", new Octasphere(0, 1f));
	private final Camera camera;

	public UnknownShipsModel(Coordinates place, Camera camera, AssetManager assets) {
		this(place, List.of(), camera, assets);
	}

	/**
	 * @param path from where the ships are to the planet of the player
	 */
	public UnknownShipsModel(ApproachRow ships, MapPath path, Camera camera, AssetManager assets) {
		this(ships.place(), path.legs(), camera, assets);
	}

	private UnknownShipsModel(Coordinates place, List<MapPath.Leg> way, Camera camera, AssetManager assets) {
		super("unknown");
		this.camera = camera;
		Material material = new UnshadedMaterial(assets, COLOUR);
		marker.setMaterial(material);
		marker.setLocalTranslation(new MapPosition(place).vector());
		attachChild(marker);
		way.forEach(leg -> {
			Geometry line = new Geometry("approach", new Line(leg.start(), leg.end()));
			line.setMaterial(material);
			attachChild(line);
		});
	}

	@Override
	public void updateLogicalState(float tpf) {
		super.updateLogicalState(tpf);
		marker.setLocalScale(camera.getLocation().distance(marker.getWorldTranslation()) * SIZE_PER_DISTANCE);
	}
}
