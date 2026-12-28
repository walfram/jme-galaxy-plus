package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.control.AbstractControl;
import com.simsilica.lemur.Panel;

/**
 * Keeps a panel in the upper right corner of the program's window, also when either of them changes its size.
 */
public final class TopRightControl extends AbstractControl {
	private static final float MARGIN = 10f;

	private final Camera camera;
	private final float above;

	/**
	 * @param camera as large as the window
	 */
	public TopRightControl(Camera camera) {
		this(camera, 0f);
	}

	/**
	 * @param camera as large as the window
	 * @param above  height of what is along the upper edge of the window
	 */
	public TopRightControl(Camera camera, float above) {
		this.camera = camera;
		this.above = above;
	}

	@Override
	protected void controlUpdate(float tpf) {
		Vector3f size = ((Panel) spatial).getPreferredSize();
		// whole pixels, or the letters get blurry
		spatial.setLocalTranslation(Math.round(camera.getWidth() - size.x - MARGIN), camera.getHeight() - above - MARGIN, 0f);
	}

	@Override
	protected void controlRender(RenderManager renderManager, ViewPort viewPort) {
		// nothing to draw
	}
}
