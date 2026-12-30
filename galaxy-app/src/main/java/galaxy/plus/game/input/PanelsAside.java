package galaxy.plus.game.input;

import com.jme3.app.Application;
import com.jme3.renderer.ViewPort;
import com.simsilica.lemur.event.MouseAppState;
import com.simsilica.lemur.event.PickState;

/**
 * Keeps the mouse from the panels while the map is dragged or turned. Otherwise a panel under the mouse would swallow the release
 * of the button, and the map would stick to the mouse.
 */
public final class PanelsAside {
	private final MouseAppState picking;
	private final ViewPort panels;

	public PanelsAside(Application app) {
		this.picking = app.getStateManager().getState(MouseAppState.class);
		this.panels = app.getGuiViewPort();
	}

	public void push() {
		picking.removeCollisionRoot(panels);
	}

	public void takeBack() {
		picking.addCollisionRoot(panels, PickState.PICK_LAYER_GUI);
	}
}
