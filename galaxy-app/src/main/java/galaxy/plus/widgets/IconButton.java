package galaxy.plus.widgets;

import com.jme3.asset.AssetManager;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.math.Vector2f;
import com.jme3.scene.Spatial;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.HAlignment;
import com.simsilica.lemur.VAlignment;
import com.simsilica.lemur.component.IconComponent;
import com.simsilica.lemur.event.DefaultMouseListener;
import com.simsilica.lemur.style.ElementId;

/**
 * A button with an icon instead of a text.
 */
public final class IconButton extends Button {
	private static final float ICON_SIZE = 32f;

	public IconButton(IconImage image, AssetManager assets) {
		super("", new ElementId("icon.button"));
		IconComponent icon = new IconComponent(image.texture(assets), new Vector2f(1f, 1f), 0f, 0f, 0.01f, false);
		icon.setIconSize(new Vector2f(ICON_SIZE, ICON_SIZE));
		icon.setHAlignment(HAlignment.Center);
		icon.setVAlignment(VAlignment.Center);
		icon.setColor(getColor());
		setIcon(icon);
	}

	/**
	 * Also while the button is disabled.
	 */
	public void onHover(Runnable onEnter, Runnable onLeave) {
		addMouseListener(new DefaultMouseListener() {
			@Override
			public void mouseEntered(MouseMotionEvent event, Spatial target, Spatial capture) {
				onEnter.run();
			}

			@Override
			public void mouseExited(MouseMotionEvent event, Spatial target, Spatial capture) {
				onLeave.run();
			}
		});
	}
}
