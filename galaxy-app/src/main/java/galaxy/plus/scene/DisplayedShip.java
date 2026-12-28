package galaxy.plus.scene;

import com.jme3.asset.AssetManager;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.scene.Node;
import galaxy.ship.ShipType;

/**
 * One ship from close up, seen from the side with the nose to the right. Bigger designs look bigger.
 */
public final class DisplayedShip extends Node {
	// of a ship model
	private static final float MODEL_LENGTH = 2f;

	private final AssetManager assets;

	public DisplayedShip(AssetManager assets) {
		super("displayed-ship");
		this.assets = assets;
		rotate(0f, FastMath.HALF_PI, 0f);
	}

	public void show(ShipType design, ColorRGBA colour) {
		clear();
		attachChild(new ShipModel("ship", design, colour, assets));
		setLocalScale(new ShipHull(design).length() / MODEL_LENGTH);
	}

	public void clear() {
		detachAllChildren();
	}
}
