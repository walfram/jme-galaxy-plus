package galaxy.plus.game.input;

import com.jme3.math.Vector2f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClickOrDragTest {
	private final List<String> happened = new ArrayList<>();
	private final ClickOrDrag mouse = new ClickOrDrag(() -> happened.add("click"), (from, to) -> happened.add(from.x + " to " + to.x));

	@Test
	void should_click_with_an_unsteady_hand() {
		mouse.press(new Vector2f(10, 0));
		mouse.move(new Vector2f(12, 0));
		mouse.release(new Vector2f(13, 0));

		assertEquals(List.of("click"), happened);
	}

	@Test
	void should_drag_from_where_the_button_was_pressed() {
		mouse.press(new Vector2f(10, 0));
		mouse.move(new Vector2f(12, 0));
		mouse.move(new Vector2f(20, 0));
		mouse.release(new Vector2f(21, 0));

		assertEquals(List.of("10.0 to 20.0", "20.0 to 21.0"), happened);
	}

	@Test
	void should_do_nothing_without_the_button_or_after_it_is_cancelled() {
		mouse.move(new Vector2f(50, 0));
		mouse.press(new Vector2f(10, 0));
		mouse.cancel();
		mouse.move(new Vector2f(50, 0));
		mouse.release(new Vector2f(50, 0));

		assertEquals(List.of(), happened);
	}
}
