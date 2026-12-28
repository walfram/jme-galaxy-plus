package galaxy.plus.widgets;

import com.jme3.math.Vector3f;
import com.jme3.renderer.Camera;
import com.jme3.renderer.RenderManager;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.control.AbstractControl;
import com.simsilica.lemur.Panel;

/**
 * Keeps a panel along the upper edge of the program's window, and as wide as the window.
 */
public final class TopBarControl extends AbstractControl {
	private final Camera camera;

	/**
	 * @param camera as large as the window
	 */
	public TopBarControl(Camera camera) {
		this.camera = camera;
	}

	@Override
	protected void controlUpdate(float tpf) {
		Panel panel = (Panel) spatial;
		Vector3f size = panel.getPreferredSize();
		if (size.x != camera.getWidth()) {
			panel.setPreferredSize(new Vector3f(camera.getWidth(), size.y, 0f));
		}
		panel.setLocalTranslation(0f, camera.getHeight(), 0f);
	}

	@Override
	protected void controlRender(RenderManager renderManager, ViewPort viewPort) {
		// nothing to draw
	}
}
