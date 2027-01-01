package galaxy.designer;

import com.jme3.asset.AssetManager;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import shared.jme.material.LightingMaterial;
import shared.jme.material.UnshadedMaterial;
import shared.jme.mesh.Face;
import shared.jme.mesh.FlatShadedMesh;

import java.util.List;

/**
 * The prototype ship, 2 long and with its bow at +z.
 */
final class ShipModel extends Node {
	private static final int SIDES = 14;

	private static final ColorRGBA STEEL = new ColorRGBA().setAsSrgb(0.50f, 0.56f, 0.65f, 1f);
	private static final ColorRGBA DARK_STEEL = new ColorRGBA().setAsSrgb(0.30f, 0.34f, 0.41f, 1f);
	private static final ColorRGBA WINDOWS = new ColorRGBA().setAsSrgb(0.45f, 0.85f, 0.85f, 1f);
	private static final ColorRGBA ENGINE = new ColorRGBA().setAsSrgb(0.95f, 0.55f, 0.25f, 1f);
	private static final ColorRGBA GLOW = new ColorRGBA().setAsSrgb(1f, 0.83f, 0.45f, 1f);

	ShipModel(AssetManager assets) {
		super("ship");
		ShipHull hull = new ShipHull(new HullSection(SIDES));
		add("body", hull.body(), new LightingMaterial(assets, STEEL));
		add("collar", hull.collar(), new LightingMaterial(assets, DARK_STEEL));
		add("nozzle", hull.nozzle(), new LightingMaterial(assets, ENGINE));
		add("glow", hull.glow(), new UnshadedMaterial(assets, GLOW));

		Bridge bridge = new Bridge();
		add("tower", bridge.tower(), new LightingMaterial(assets, STEEL));
		add("windows", bridge.windows(), new LightingMaterial(assets, WINDOWS));
		add("roof", bridge.roof(), new LightingMaterial(assets, STEEL));
	}

	private void add(String part, List<Face> faces, Material material) {
		Geometry geometry = new Geometry(part, new FlatShadedMesh(faces));
		geometry.setMaterial(material);
		attachChild(geometry);
	}
}
