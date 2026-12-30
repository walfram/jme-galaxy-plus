package galaxy.plus.widgets;

import com.jme3.input.event.MouseMotionEvent;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.event.DefaultMouseListener;

/**
 * Does something when the mouse comes over a widget, and when it leaves it again.
 */
public final class HoverListener extends DefaultMouseListener {
	private final Runnable onEnter;
	private final Runnable onLeave;

	public HoverListener(Runnable onEnter, Runnable onLeave) {
		this.onEnter = onEnter;
		this.onLeave = onLeave;
	}

	@Override
	public void mouseEntered(MouseMotionEvent event, Spatial target, Spatial capture) {
		onEnter.run();
	}

	@Override
	public void mouseExited(MouseMotionEvent event, Spatial target, Spatial capture) {
		onLeave.run();
	}
}
