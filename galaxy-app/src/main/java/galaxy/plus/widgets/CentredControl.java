package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.control.AbstractControl;
import com.simsilica.lemur.Panel;

/**
 * Keeps a panel in the middle of the program's window, also when either of them changes its size.
 */
public final class CentredControl extends AbstractControl {
	private final Camera camera;

	/**
	 * @param camera as large as the window
	 */
	public CentredControl(Camera camera) {
		this.camera = camera;
	}

	@Override
	protected void controlUpdate(float tpf) {
		Vector3f size = ((Panel) spatial).getPreferredSize();
		// whole pixels, or the letters get blurry
		spatial.setLocalTranslation(
				Math.round((camera.getWidth() - size.x) / 2f),
				Math.round((camera.getHeight() + size.y) / 2f),
				0f);
	}

	@Override
	protected void controlRender(RenderManager renderManager, ViewPort viewPort) {
		// nothing to draw
	}
}
