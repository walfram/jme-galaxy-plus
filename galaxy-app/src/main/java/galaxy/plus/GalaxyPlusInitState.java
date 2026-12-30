package galaxy.plus;

import galaxy.plus.scene.DebugShapesState;
import com.jme3.app.Application;
import com.jme3.app.FlyCamAppState;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.AppStateManager;
import com.jme3.app.state.BaseAppState;
import com.jme3.input.InputManager;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.math.ColorRGBA;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import shared.jme.InitLemurState;

/**
 * Prepares what all views share: Lemur and its style, the light, and shapes for debugging.
 */
public final class GalaxyPlusInitState extends BaseAppState {
	private static final ColorRGBA SPACE = new ColorRGBA().setAsSrgb(0.01f, 0.01f, 0.06f, 1f);
	private static final Vector3f VIEWPOINT = new Vector3f(60f, 80f, 160f);

	private final InitLemurState lemur;
	private final DebugShapesState debugShapes = new DebugShapesState();
	private final DirectionalLight sun = new DirectionalLight(new Vector3f(-1f, -2f, -1f).normalizeLocal(), ColorRGBA.White);
	private final AmbientLight ambient = new AmbientLight(ColorRGBA.White.mult(0.3f));

	public GalaxyPlusInitState() {
		this(new InitLemurState());
	}

	public GalaxyPlusInitState(InitLemurState lemur) {
		this.lemur = lemur;
	}

	/**
	 * Attaches Lemur here and not in {@link #initialize}, because then it would start one frame later, after states
	 * that already create widgets.
	 */
	@Override
	public void stateAttached(AppStateManager stateManager) {
		stateManager.attach(lemur);
		stateManager.attach(debugShapes);
	}

	@Override
	protected void initialize(Application app) {
		getStateManager().detach(getState(FlyCamAppState.class));
		releaseEscape(app.getInputManager());

		app.getViewPort().setBackgroundColor(SPACE);
		app.getCamera().setLocation(VIEWPOINT);
		app.getCamera().lookAt(Vector3f.ZERO, Vector3f.UNIT_Y);
	}

	/**
	 * Otherwise Escape would close the program at once.
	 */
	private void releaseEscape(InputManager input) {
		if (input.hasMapping(SimpleApplication.INPUT_MAPPING_EXIT)) {
			input.deleteMapping(SimpleApplication.INPUT_MAPPING_EXIT);
		}
	}

	@Override
	protected void onEnable() {
		Node root = root();
		root.addLight(sun);
		root.addLight(ambient);
	}

	@Override
	protected void onDisable() {
		Node root = root();
		root.removeLight(sun);
		root.removeLight(ambient);
	}

	private Node root() {
		return ((SimpleApplication) getApplication()).getRootNode();
	}

	@Override
	protected void cleanup(Application app) {
		getStateManager().detach(debugShapes);
		getStateManager().detach(lemur);
	}
}
