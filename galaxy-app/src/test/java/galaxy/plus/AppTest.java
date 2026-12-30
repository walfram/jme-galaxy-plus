package galaxy.plus;

import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.MouseInput;
import com.jme3.input.event.KeyInputEvent;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.input.event.MouseMotionEvent;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.system.AppSettings;
import com.jme3.system.JmeContext;
import com.simsilica.lemur.Button;
import com.simsilica.lemur.Label;
import com.simsilica.lemur.TextField;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GameSessionState;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFile;
import galaxy.plus.saving.SaveSlot;
import galaxy.plus.scene.GroundPoint;
import galaxy.plus.settings.SettingsFile;
import galaxy.plus.widgets.IconButton;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real program with real clicks and keys, but without a window. The tests of each view extend this class.
 */
abstract class AppTest {
	static final List<String> MENU = List.of("Galaxy Plus", "Continue game", "New game", "Settings", "Exit");
	// what is visible over a new map
	static final List<String> MAP = List.of("Turn 0", "Undo", "End turn");
	static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new Weapons(), new Shields(), new CargoBay(10.0));

	@TempDir
	Path folder;
	SaveSlot slot;
	GalaxyPlusApp app;

	@BeforeEach
	void startWithoutWindow() throws Exception {
		slot = new SaveFile(folder, "game");
		app = new GalaxyPlusApp(new GalaxyPlusInitState(new LemurWithoutWindow()), slot, new SettingsFile(folder.resolve("settings.json")));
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

	void clickOnIcon(int number) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label icon = labels().stream().filter(IconButton.class::isInstance).toList().get(number);
			return icon.getWorldTranslation().add(icon.getSize().x / 2f, -icon.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	List<String> fieldTexts() {
		List<String> result = new ArrayList<>();
		app.getGuiNode().depthFirstTraversal(spatial -> {
			if (spatial instanceof TextField field) {
				result.add(field.getText());
			}
		});
		return result;
	}

	/**
	 * On its text, because the rest of its width takes no clicks.
	 */
	void clickOnBox(String text) throws Exception {
		Vector3f box = onRenderThread(() -> labels().stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow()
				.getWorldTranslation().add(40f, -12f, 0f));
		click((int) box.x, (int) box.y);
	}

	/**
	 * Replaces what is in a field.
	 */
	void typeName(int field, String name) throws Exception {
		Vector3f middle = fieldMiddle(field);
		click((int) middle.x, (int) middle.y);
		press(KeyInput.KEY_END);
		for (int left = onRenderThread(() -> fieldTexts().get(field).length()); left > 0; left--) {
			press(KeyInput.KEY_BACK);
		}
		type(name);
	}

	void press(int key) throws Exception {
		onInput(input -> {
			input.onKeyEvent(new KeyInputEvent(key, '\0', true, false));
			input.onKeyEvent(new KeyInputEvent(key, '\0', false, false));
		});
	}

	void clickOnButton(String text) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label button = labels().stream().filter(label -> label instanceof Button && text.equals(label.getText())).findFirst().orElseThrow();
			return button.getWorldTranslation().add(button.getSize().x / 2f, -button.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	boolean isEnabled(String button) throws Exception {
		return onRenderThread(() -> labels().stream().filter(label -> label instanceof Button && button.equals(label.getText()))
				.map(Button.class::cast).anyMatch(Button::isEnabled));
	}

	/**
	 * Zooms out until the planet is in the window, but not under the panel in the corner.
	 */
	void clickOnPlanet(Planet planet) throws Exception {
		String name = "planet " + planet.planetId().value();
		for (int i = 0; i < 30; i++) {
			Vector3f seen = onRenderThread(() -> app.getCamera().getScreenCoordinates(app.getRootNode().getChild(name).getWorldTranslation()));
			if (seen.x > 320f && seen.x < 1270f && seen.y > 10f && seen.y < 790f) {
				click((int) seen.x, (int) seen.y);
				return;
			}
			move(640, 400, -120);
		}
		throw new IllegalStateException("The planet can't be seen");
	}

	Product product(Planet planet, GameContext game) throws Exception {
		return onRenderThread(() -> game.productions().atPlanet(planet).orElseThrow().product());
	}

	Planet homeOf(Race race, GameContext game) {
		return game.planets().ownedBy(race).stream().max(Comparator.comparingDouble(planet -> planet.size().value())).orElseThrow();
	}

	/**
	 * Starts this game as the main menu does.
	 */
	void enter(PlayedGame played) throws Exception {
		onRenderThread(() -> {
			MainMenuViewState menu = app.getStateManager().getState(MainMenuViewState.class);
			menu.setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(played, new Autosave(slot), () -> menu.setEnabled(true)));
		});
	}

	void play(GameContext game, GeneratedGame generated) throws Exception {
		enter(new PlayedGame(game, generated.player()));
		waitForMap();
	}

	void showPlanet(Planet planet) throws Exception {
		onRenderThread(() -> {
			app.getStateManager().getState(GameSessionState.class).showPlanet(planet.planetId());
			return true;
		});
	}

	String textStartingWith(String start) throws Exception {
		return menuTexts().stream().filter(text -> text.startsWith(start)).findFirst().orElseThrow();
	}

	void type(String text) throws Exception {
		for (char letter : text.toCharArray()) {
			onInput(input -> {
				input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_C, letter, true, false));
				input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_C, letter, false, false));
			});
		}
	}

	Vector3f fieldMiddle(int number) throws Exception {
		return onRenderThread(() -> {
			List<TextField> fields = new ArrayList<>();
			app.getGuiNode().depthFirstTraversal(spatial -> {
				if (spatial instanceof TextField field) {
					fields.add(field);
				}
			});
			TextField field = fields.get(number);
			return field.getWorldTranslation().add(field.getSize().x / 2f, -field.getSize().y / 2f, 0f);
		});
	}

	void clickOnStep(String sign, int number) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label step = labels().stream().filter(label -> sign.equals(label.getText())).toList().get(number);
			return step.getWorldTranslation().add(step.getSize().x / 2f, -step.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	boolean isInScene(String name) throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild(name) != null);
	}

	boolean isMarked() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("selection") != null);
	}

	void startGame() throws Exception {
		waitUntil(() -> menuTexts().contains("New game"));
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Start"));
		clickOn("Start");
		waitForMap();
	}

	/**
	 * The menu bar gets its full width one frame after it appears. A click on "End turn" before that would miss.
	 */
	void waitForMap() throws Exception {
		waitUntil(() -> !planets().isEmpty() && middleOf("End turn").x > 1100f);
	}

	List<Spatial> planets() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("planets") instanceof Node planets
				? List.copyOf(planets.getChildren()) : List.of());
	}

	Vector3f groundAt(int x, int y) throws Exception {
		return onRenderThread(() -> new GroundPoint(app.getCamera(), new Vector2f(x, y)).vector());
	}

	Vector3f cameraLocation() throws Exception {
		return onRenderThread(() -> app.getCamera().getLocation().clone());
	}

	void assertClose(Vector3f expected, Vector3f actual) {
		assertTrue(expected.distance(actual) < 0.1f, () -> "Expected %s, but got %s".formatted(expected, actual));
	}

	void waitForMenu() throws Exception {
		waitUntil(() -> menuTexts().equals(MENU));
	}

	/**
	 * @param savedTurn of the game that can be continued
	 */
	void waitForMenu(int savedTurn) throws Exception {
		waitUntil(() -> menuTexts().equals(List.of("Galaxy Plus", "Continue game (turn %d)".formatted(savedTurn), "New game", "Settings", "Exit")));
	}

	void key(boolean pressed) throws Exception {
		onInput(input -> input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_ESCAPE, '\0', pressed, false)));
	}

	void clickOn(String text) throws Exception {
		Vector3f middle = middleOf(text);
		click((int) middle.x, (int) middle.y);
	}

	void click(int x, int y) throws Exception {
		move(x, y, 0);
		button(MouseInput.BUTTON_LEFT, true, x, y);
		button(MouseInput.BUTTON_LEFT, false, x, y);
	}

	void move(int x, int y, int wheel) throws Exception {
		onInput(input -> input.onMouseMotionEvent(new MouseMotionEvent(x, y,
				x - (int) input.getCursorPosition().x, y - (int) input.getCursorPosition().y, wheel, wheel)));
	}

	void button(int button, boolean pressed, int x, int y) throws Exception {
		onInput(input -> input.onMouseButtonEvent(new MouseButtonEvent(button, pressed, x, y)));
	}

	Vector3f middleOf(String text) throws Exception {
		return onRenderThread(() -> {
			Label found = labels().stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow();
			return found.getWorldTranslation().add(found.getSize().x / 2f, -found.getSize().y / 2f, 0f);
		});
	}

	/**
	 * The engine only takes events while it reads the mouse and the keyboard, which there are none of here.
	 */
	void onInput(Consumer<InputManager> events) throws Exception {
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

	void waitUntil(Callable<Boolean> condition) throws Exception {
		assertTimeoutPreemptively(Duration.ofSeconds(30), () -> {
			while (!condition.call()) {
				Thread.sleep(10);
			}
		}, () -> "The screen shows something else");
	}

	List<String> menuTexts() throws Exception {
		return onRenderThread(() -> labels().stream().map(Label::getText).filter(text -> !text.isBlank()).toList());
	}

	List<Label> labels() {
		List<Label> labels = new ArrayList<>();
		app.getGuiNode().depthFirstTraversal(spatial -> {
			if (spatial instanceof Label label) {
				labels.add(label);
			}
		});
		return labels;
	}

	<T> T onRenderThread(Callable<T> task) throws Exception {
		return app.enqueue(task).get(30, TimeUnit.SECONDS);
	}
}
