package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import galaxy.ship.ShipType;
import shared.jme.material.LightingMaterial;
import shared.jme.mesh.Face;
import shared.jme.mesh.FlatShadedMesh;

import java.util.List;

/**
 * A ship of a certain design, 2 long and with its nose at +z.
 */
public final class ShipModel extends Node {
	private static final ColorRGBA NOZZLE = new ColorRGBA().setAsSrgb(0.95f, 0.55f, 0.20f, 1f);
	private static final ColorRGBA COLLARS = new ColorRGBA().setAsSrgb(0.45f, 0.75f, 0.95f, 1f);
	private static final ColorRGBA BARRELS = new ColorRGBA().setAsSrgb(0.75f, 0.78f, 0.82f, 1f);

	private final AssetManager assets;

	/**
	 * @param colour of the hull, which shows whose ship it is
	 */
	public ShipModel(String name, ShipType design, ColorRGBA colour, AssetManager assets) {
		super(name);
		this.assets = assets;
		ShipHull hull = new ShipHull(design);
		add("body", hull.body(), colour);
		add("nozzle", hull.nozzle(), NOZZLE);
		add("collars", hull.collars(), COLLARS);
		add("barrels", hull.barrels(), BARRELS);
	}

	private void add(String part, List<Face> faces, ColorRGBA colour) {
		if (faces.isEmpty()) {
			return;
		}
		Geometry geometry = new Geometry(part, new FlatShadedMesh(faces));
		geometry.setMaterial(new LightingMaterial(assets, colour));
		attachChild(geometry);
	}
}
