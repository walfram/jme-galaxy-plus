package galaxy.plus.widgets;

import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.control.AbstractControl;

/**
 * Keeps a panel in the upper left corner of the program's window, also when the window changes its size.
 */
public final class TopLeftControl extends AbstractControl {
	private static final float MARGIN = 10f;

	private final Camera camera;

	/**
	 * @param camera as large as the window
	 */
	public TopLeftControl(Camera camera) {
		this.camera = camera;
	}

	@Override
	protected void controlUpdate(float tpf) {
		spatial.setLocalTranslation(MARGIN, camera.getHeight() - MARGIN, 0f);
	}

	@Override
	protected void controlRender(RenderManager renderManager, ViewPort viewPort) {
		// nothing to draw
	}
}
