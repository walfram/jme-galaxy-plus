package galaxy.plus.game.input;

import com.jme3.math.Vector2f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DoubleClickTest {
	private final DoubleClick clicks = new DoubleClick();
	private final Vector2f place = new Vector2f(100f, 100f);

	@Test
	void should_need_two_quick_clicks_at_the_same_place() {
		assertFalse(clicks.completedBy(place, 1f));
		assertTrue(clicks.isAwaited(place, 1.2f));
		assertTrue(clicks.completedBy(new Vector2f(102f, 100f), 1.2f));
	}

	@Test
	void should_not_count_a_late_or_distant_click() {
		clicks.completedBy(place, 1f);
		assertFalse(clicks.completedBy(place, 2f));
		assertFalse(clicks.completedBy(new Vector2f(120f, 100f), 2.1f));
	}

	@Test
	void should_start_anew_with_the_third_click() {
		clicks.completedBy(place, 1f);
		clicks.completedBy(place, 1.1f);
		assertFalse(clicks.completedBy(place, 1.2f));
	}

	@Test
	void should_not_wait_once_the_mouse_was_elsewhere() {
		clicks.completedBy(place, 1f);
		clicks.move(new Vector2f(300f, 100f));
		clicks.move(place);
		assertFalse(clicks.completedBy(place, 1.1f));
	}

	@Test
	void should_forget_the_first_click() {
		clicks.completedBy(place, 1f);
		clicks.forget();
		assertFalse(clicks.isAwaited(place, 1f));
	}
}
