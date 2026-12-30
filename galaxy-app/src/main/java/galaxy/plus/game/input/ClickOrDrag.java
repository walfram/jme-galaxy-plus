package galaxy.plus.game.input;

import com.jme3.math.Vector2f;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Tells a click from dragging while the mouse button is down.
 */
public final class ClickOrDrag {
	private static final float CLICK_PIXELS = 4f;

	private final Runnable onClick;
	private final BiConsumer<Vector2f, Vector2f> onDrag;

	private Optional<Vector2f> pressed = Optional.empty();
	private boolean dragging = false;

	/**
	 * @param onDrag gets where the mouse was before and where it is now
	 */
	public ClickOrDrag(Runnable onClick, BiConsumer<Vector2f, Vector2f> onDrag) {
		this.onClick = onClick;
		this.onDrag = onDrag;
	}

	public void press(Vector2f point) {
		pressed = Optional.of(point);
		dragging = false;
	}

	public void move(Vector2f point) {
		pressed.ifPresent(from -> {
			// a hand is never quite still during a click
			dragging = dragging || from.distance(point) > CLICK_PIXELS;
			if (dragging) {
				onDrag.accept(from, point);
				pressed = Optional.of(point);
			}
		});
	}

	public void release(Vector2f point) {
		// the mouse may have moved since the last frame
		move(point);
		boolean clicked = pressed.isPresent() && !dragging;
		cancel();
		if (clicked) {
			onClick.run();
		}
	}

	/**
	 * Forgets that the button is down.
	 */
	public void cancel() {
		pressed = Optional.empty();
	}
}
