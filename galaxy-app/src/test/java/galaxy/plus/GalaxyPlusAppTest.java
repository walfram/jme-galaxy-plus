package galaxy.plus;

import com.jme3.app.FlyCamAppState;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Label;
import galaxy.plus.menu.MainMenuViewState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real program with real clicks and keys, but without a window.
 */
class GalaxyPlusAppTest {
	private static final List<String> MENU = List.of("Galaxy Plus", "Continue game", "New game", "Settings", "Exit");

	private GalaxyPlusApp app;

	@BeforeEach
	void startWithoutWindow() throws Exception {
		app = new GalaxyPlusApp(new GalaxyPlusInitState(new LemurWithoutWindow()));
		AppSettings settings = new AppSettings(true);
		settings.setResolution(1280, 800);
		app.setSettings(settings);
		app.start(JmeContext.Type.Headless);
		waitUntil(() -> onRenderThread(() -> !app.getGuiNode().getChildren().isEmpty()
				&& app.getStateManager().getState(MainMenuViewState.class) instanceof MainMenuViewState menu && menu.isInitialized()));
	}

	@AfterEach
	void stop() {
		// waits for ever if the engine has crashed
		assertTimeoutPreemptively(Duration.ofSeconds(30), () -> app.stop(true));
	}

	@Test
	void should_prepare_the_scene() throws Exception {
		assertTrue(onRenderThread(() -> app.getStateManager().getState(FlyCamAppState.class) == null));
		assertEquals(2, onRenderThread(() -> app.getRootNode().getLocalLightList().size()));
		Node debug = onRenderThread(() -> (Node) app.getRootNode().getChild("debug"));
		assertTrue(onRenderThread(() -> debug.getChild("debug-grid") != null && debug.getChild("axes node") != null));
	}

	@Test
	void should_show_the_menu_in_the_middle() throws Exception {
		waitForMenu();
		Vector3f title = middleOf("Galaxy Plus");
		assertEquals(640f, title.x, 1f);
	}

	@Test
	void should_not_react_to_what_does_not_exist_yet() throws Exception {
		waitForMenu();
		clickOn("Continue game");
		clickOn("Settings");
		assertEquals(MENU, menuTexts());
	}

	@Test
	void should_choose_the_options_of_a_new_game_and_start_it() throws Exception {
		waitForMenu();
		clickOn("New game");
		waitUntil(() -> menuTexts().containsAll(List.of("Number of races", "5", "Planets per race", "10", "Start", "Cancel")));

		// the first spinner is for the races
		clickOn("+");
		waitUntil(() -> menuTexts().contains("6"));
		for (int i = 0; i < 6; i++) {
			clickOn("-");
		}
		waitUntil(() -> menuTexts().contains("2"));

		clickOn("Start");
		waitForMenu();
	}

	@Test
	void should_go_back_to_the_menu() throws Exception {
		waitForMenu();
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Cancel"));
		clickOn("Cancel");
		waitForMenu();

		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Cancel"));
		key(true);
		key(false);
		waitForMenu();
	}

	@Test
	void should_exit() throws Exception {
		waitForMenu();
		clickOn("Exit");
		waitUntil(() -> !app.getContext().isCreated());
		assertFalse(app.getContext().isCreated());
	}

	private void waitForMenu() throws Exception {
		waitUntil(() -> menuTexts().equals(MENU));
	}

	private void key(boolean pressed) throws Exception {
		onInput(input -> input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_ESCAPE, '\0', pressed, false)));
	}

	private void clickOn(String text) throws Exception {
		Vector3f middle = middleOf(text);
		int x = (int) middle.x;
		int y = (int) middle.y;
		onInput(input -> input.onMouseMotionEvent(new MouseMotionEvent(x, y,
				x - (int) input.getCursorPosition().x, y - (int) input.getCursorPosition().y, 0, 0)));
		onInput(input -> input.onMouseButtonEvent(new MouseButtonEvent(MouseInput.BUTTON_LEFT, true, x, y)));
		onInput(input -> input.onMouseButtonEvent(new MouseButtonEvent(MouseInput.BUTTON_LEFT, false, x, y)));
	}

	private Vector3f middleOf(String text) throws Exception {
		return onRenderThread(() -> {
			Label found = labels().stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow();
			return found.getWorldTranslation().add(found.getSize().x / 2f, -found.getSize().y / 2f, 0f);
		});
	}

	/**
	 * The engine only takes events while it reads the mouse and the keyboard, which there are none of here.
	 */
	private void onInput(Consumer<InputManager> events) throws Exception {
		onRenderThread(() -> {
			Field permitted = InputManager.class.getDeclaredField("eventsPermitted");
			permitted.setAccessible(true);
			permitted.setBoolean(app.getInputManager(), true);
			events.accept(app.getInputManager());
			permitted.setBoolean(app.getInputManager(), false);
			return true;
		});
		// the events are handled in the next frame, which may be the last one
		Future<Boolean> frame = app.enqueue(() -> true);
		waitUntil(() -> frame.isDone() || !app.getContext().isCreated());
	}

	private void waitUntil(Callable<Boolean> condition) throws Exception {
		assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
			while (!condition.call()) {
				Thread.sleep(10);
			}
		}, () -> "The screen shows something else");
	}

	private List<String> menuTexts() throws Exception {
		return onRenderThread(() -> labels().stream().map(Label::getText).toList());
	}

	private List<Label> labels() {
		List<Label> labels = new ArrayList<>();
		app.getGuiNode().depthFirstTraversal(spatial -> {
			if (spatial instanceof Label label) {
				labels.add(label);
			}
		});
		return labels;
	}

	private <T> T onRenderThread(Callable<T> task) throws Exception {
		return app.enqueue(task).get(30, TimeUnit.SECONDS);
	}
}
