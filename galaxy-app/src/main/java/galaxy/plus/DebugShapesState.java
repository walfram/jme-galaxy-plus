package galaxy.plus;

import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetManager;
import com.jme3.scene.Node;
import jme3utilities.debug.AxesVisualizer;
import shared.jme.debug.DebugGrid;

/**
 * A grid in the xz plane and arrows along the axes. A view they would be in the way of disables them.
 */
public final class DebugShapesState extends BaseAppState {
	private static final float GRID_CELL = 8f;
	// wide enough for the largest map
	private static final int GRID_LINES = 49;
	private static final float ARROW_LENGTH = 32f;

	private final Node debugNode = new Node("debug");

	@Override
	protected void initialize(Application app) {
		AssetManager assets = app.getAssetManager();
		new DebugGrid(assets, GRID_CELL, GRID_LINES).attachTo(debugNode);
		AxesVisualizer arrows = new AxesVisualizer(assets, ARROW_LENGTH, 1f);
		debugNode.addControl(arrows);
		arrows.setEnabled(true);
	}

	@Override
	protected void onEnable() {
		((SimpleApplication) getApplication()).getRootNode().attachChild(debugNode);
	}

	@Override
	protected void onDisable() {
		debugNode.removeFromParent();
	}

	@Override
	protected void cleanup(Application app) {
		// nothing to release
	}
}
