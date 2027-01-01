package galaxy.designer;

import com.jme3.bounding.BoundingBox;
import com.jme3.input.InputManager;
import com.jme3.input.MouseInput;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.math.Vector3f;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real program with a real mouse, but without a window.
 */
class ShipDesignerAppTest {
	private static final int FAR = 100_000;

	private final ShipDesignerApp app = new ShipDesignerApp();

	@BeforeEach
	void startWithoutWindow() throws Exception {
		AppSettings settings = new AppSettings(true);
		settings.setResolution(1280, 800);
		app.setSettings(settings);
		app.start(JmeContext.Type.Headless);
		waitForCamera(place -> Math.abs(place.length() - 2.5f) < 0.01f);
	}

	@AfterEach
	void stop() {
		// waits for ever if the engine has crashed
		assertTimeoutPreemptively(Duration.ofSeconds(30), () -> app.stop(true));
	}

	@Test
	void should_zoom_with_the_wheel_but_stay_outside_the_ship() throws Exception {
		move(0, 0, 120);
		waitForCamera(place -> place.length() < 2.4f);
		move(0, 0, FAR);
		waitForCamera(place -> Math.abs(place.length() - 1.2f) < 0.01f);
		move(0, 0, -FAR);
		waitForCamera(place -> Math.abs(place.length() - 12f) < 0.01f);
	}

	@Test
	void should_only_rotate_while_a_button_is_down() throws Exception {
		Vector3f before = camera();
		move(200, 0, 0);
		assertEquals(before, camera());

		press(true);
		move(200, 0, 0);
		waitForCamera(place -> place.distance(before) > 0.1f);
		assertEquals(before.y, camera().y, 0.01f);
		press(false);
	}

	@Test
	void should_show_the_ship_from_above_and_below() throws Exception {
		press(true);
		dragUntil(-20, place -> place.y > 2.4f);
		dragUntil(20, place -> place.y < -2.4f);
		press(false);
	}

	@Test
	void should_show_a_grid_of_256_units_to_each_side() throws Exception {
		BoundingBox grid = app.enqueue(() -> (BoundingBox) app.getRootNode().getChild("world-units").getWorldBound())
			.get(10, TimeUnit.SECONDS);
		// the arrows are inside it
		assertEquals(256f, grid.getXExtent(), 0.001f);
		assertEquals(256f, grid.getZExtent(), 0.001f);
		assertEquals(0f, grid.getCenter().x, 0.001f);
		assertEquals(0f, grid.getCenter().z, 0.001f);
	}

	@Test
	void should_show_arrows_longer_than_the_ship_along_the_axes() throws Exception {
		for (String axis : new String[]{"xAxis", "yAxis", "zAxis"}) {
			float length = app.enqueue(() -> app.getRootNode().getChild(axis).getWorldScale().x).get(10, TimeUnit.SECONDS);
			assertEquals(2f, length, 0.001f, axis);
		}
	}

	/**
	 * In small steps, because the engine ignores one that would go over the top.
	 */
	private void dragUntil(int step, Predicate<Vector3f> place) throws Exception {
		for (int i = 0; i < 100 && !place.test(camera()); i++) {
			move(0, step, 0);
		}
		assertTrue(place.test(camera()), "the camera is at " + camera());
	}

	private void press(boolean down) throws Exception {
		onInput(input -> input.onMouseButtonEvent(new MouseButtonEvent(MouseInput.BUTTON_LEFT, down, 640, 400)));
	}

	private void move(int x, int y, int wheel) throws Exception {
		onInput(input -> input.onMouseMotionEvent(new MouseMotionEvent(640, 400, x, y, wheel, wheel)));
	}

	/**
	 * The engine only takes events while it reads the mouse, which there is none of here.
	 */
	private void onInput(Consumer<InputManager> events) throws Exception {
		app.enqueue(() -> {
			Field permitted = InputManager.class.getDeclaredField("eventsPermitted");
			permitted.setAccessible(true);
			permitted.setBoolean(app.getInputManager(), true);
			events.accept(app.getInputManager());
			permitted.setBoolean(app.getInputManager(), false);
			return true;
		}).get(10, TimeUnit.SECONDS);
		// the events are handled in the next frame
		app.enqueue(() -> true).get(10, TimeUnit.SECONDS);
	}

	private Vector3f camera() throws Exception {
		return app.enqueue(() -> app.getCamera().getLocation().clone()).get(10, TimeUnit.SECONDS);
	}

	private void waitForCamera(Predicate<Vector3f> place) throws Exception {
		long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
		while (!place.test(camera())) {
			assertTrue(System.nanoTime() < end, "the camera is at " + camera());
			Thread.sleep(10);
		}
	}
}
