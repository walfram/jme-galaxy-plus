package galaxy.plus;

import com.jme3.app.FlyCamAppState;
import com.jme3.app.StatsAppState;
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
import galaxy.Production;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Victory;
import galaxy.plus.game.GameSessionState;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.plus.menu.MainMenuViewState;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFile;
import galaxy.plus.saving.SaveSlot;
import galaxy.plus.scene.GroundPoint;
import galaxy.plus.scene.MapPosition;
import galaxy.plus.settings.SettingsFile;
import galaxy.plus.widgets.IconButton;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import galaxy.ship.TechLevels;
import galaxy.ship.Weapons;
import galaxy.state.Launched;
import galaxy.victory.NoVictory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real program with real clicks and keys, but without a window.
 */
class GalaxyPlusAppTest {
	private static final List<String> MENU = List.of("Galaxy Plus", "Continue game", "New game", "Settings", "Exit");
	// what is visible over a new map
	private static final List<String> MAP = List.of("Turn 0", "Undo", "End turn");

	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new Weapons(), new Shields(), new CargoBay(10.0));

	@TempDir
	private Path folder;
	private SaveSlot slot;
	private GalaxyPlusApp app;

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
	void should_not_continue_a_game_that_does_not_exist() throws Exception {
		waitForMenu();
		clickOn("Continue game");
		assertEquals(MENU, menuTexts());
	}

	@Test
	void should_change_the_settings_and_keep_them() throws Exception {
		waitForMenu();
		assertTrue(isInScene("debug"));
		assertTrue(showsStatistics());
		clickOn("Settings");
		waitUntil(() -> menuTexts().containsAll(List.of("Theme", "Dark", "Light", "Back")));
		assertFalse(isEnabled("Dark"));

		clickOn("Light");
		waitUntil(() -> isEnabled("Dark"));
		assertTrue(hasDarkText("Back"));
		clickOnBox("Grid and arrows");
		waitUntil(() -> !isInScene("debug"));
		clickOnBox("Statistics of the engine");
		waitUntil(() -> !showsStatistics());
		key(true);
		key(false);
		waitForMenu();
		assertTrue(hasDarkText("Exit"));

		stop();
		startWithoutWindow();
		waitForMenu();
		assertTrue(hasDarkText("Exit"));
		assertFalse(isInScene("debug"));
		assertFalse(showsStatistics());

		// a folder where the file should be
		Files.delete(folder.resolve("settings.json"));
		Files.createDirectory(folder.resolve("settings.json"));
		clickOn("Settings");
		waitUntil(() -> menuTexts().contains("Back"));
		clickOn("Dark");
		waitUntil(() -> menuTexts().contains("Your settings couldn't be saved. They only last until you close the program."));
		clickOn("Back");
		waitForMenu();
		assertFalse(hasDarkText("Exit"));
	}

	private boolean showsStatistics() throws Exception {
		return onRenderThread(() -> app.getStateManager().getState(StatsAppState.class).getFpsText().getCullHint() != Spatial.CullHint.Always);
	}

	/**
	 * As in the light theme. Lemur doesn't tell the style of a button that has the default one.
	 */
	private boolean hasDarkText(String button) throws Exception {
		return onRenderThread(() -> labels().stream().filter(label -> button.equals(label.getText())).findFirst().orElseThrow().getColor().r < 0.5f);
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
		waitUntil(() -> planets().size() == 20);
		assertTrue(menuTexts().equals(MAP), "Nothing but the top menu covers the map");
	}

	@Test
	void should_continue_the_game_after_a_restart() throws Exception {
		startGame();
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		// a turn is saved at once, and not only when the program closes
		assertEquals(1, slot.read().orElseThrow().turn());
		List<Vector3f> places = planetPlaces();

		stop();
		startWithoutWindow();
		waitUntil(() -> menuTexts().contains("Continue game (turn 1)"));
		clickOn("Continue game (turn 1)");
		waitUntil(() -> menuTexts().equals(List.of("Turn 1", "Undo", "End turn")));
		assertEquals(places, planetPlaces());

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 2"));
	}

	private List<Vector3f> planetPlaces() throws Exception {
		return planets().stream().map(planet -> planet.getWorldTranslation().clone()).toList();
	}

	/**
	 * There is no question when the window closes, so the orders since the last turn must be kept.
	 */
	@Test
	void should_save_orders_when_the_window_is_closed() throws Exception {
		startGame();
		onRenderThread(() -> app.getStateManager().getState(GameSessionState.class).define(HAULER));
		stop();
		assertTrue(slot.read().orElseThrow().game().races().playing().getFirst().shipTypes().all().contains(HAULER));
	}

	@Test
	void should_warn_that_a_new_game_replaces_the_saved_one() throws Exception {
		startGame();
		key(true);
		key(false);
		waitForMenu(0);
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("This replaces your saved game, which is in turn 0."));
		clickOn("Cancel");
		waitForMenu(0);
	}

	@Test
	void should_say_that_the_saved_game_cannot_be_read() throws Exception {
		stop();
		Files.writeString(folder.resolve("game.json"), "{");
		startWithoutWindow();
		waitUntil(() -> menuTexts().contains("Your saved game can't be read, so you can't continue it. The file was kept as game-broken.json."));
		clickOn("Continue game");
		assertTrue(menuTexts().contains("Continue game"));
		assertEquals("{", Files.readString(folder.resolve("game-broken.json")));
	}

	@Test
	void should_ask_before_leaving_a_game_that_cannot_be_saved() throws Exception {
		startGame();
		// a folder where the unfinished file should be
		Path obstacle = Files.createDirectory(folder.resolve("game.tmp"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1 couldn't be saved. You can play on, but if you leave the game now, you lose it."));
		clickOn("Play on");
		waitUntil(() -> menuTexts().equals(List.of("Turn 1", "Undo", "End turn")));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().contains("The game isn't saved"));
		assertFalse(planets().isEmpty(), "The game goes on");
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(List.of("Turn 1", "Undo", "End turn")));

		// it works again
		Files.delete(obstacle);
		clickOn("End turn");
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));
		Files.createDirectory(obstacle);
		clickOn("End turn");
		waitUntil(() -> textStartingWith("Turn 3 couldn't").endsWith("you go back to turn 2."));
		clickOn("Leave anyway");
		waitForMenu(2);
	}

	@Test
	void should_start_at_home() throws Exception {
		startGame();
		Vector3f middle = onRenderThread(() -> new GroundPoint(app.getCamera(), new Vector2f(640f, 400f)).vector());
		assertTrue(planets().stream().anyMatch(planet -> planet.getWorldTranslation().distance(middle) < 0.1f));
	}

	@Test
	void should_move_the_map_with_the_left_button() throws Exception {
		startGame();
		Vector3f grabbed = groundAt(700, 300);
		move(700, 300, 0);
		button(MouseInput.BUTTON_LEFT, true, 700, 300);
		move(760, 350, 0);
		assertClose(grabbed, groundAt(760, 350));

		button(MouseInput.BUTTON_LEFT, false, 760, 350);
		Vector3f location = cameraLocation();
		move(800, 400, 0);
		assertEquals(location, cameraLocation());
	}

	@Test
	void should_turn_and_tilt_around_the_middle_with_the_right_button() throws Exception {
		startGame();
		Vector3f middle = groundAt(640, 400);
		Vector3f before = cameraLocation();
		move(700, 300, 0);
		button(MouseInput.BUTTON_RIGHT, true, 700, 300);
		move(800, 250, 0);
		button(MouseInput.BUTTON_RIGHT, false, 800, 250);

		assertClose(middle, groundAt(640, 400));
		assertTrue(cameraLocation().y > before.y, "Pulling the mouse down shows the map more from above");
		assertTrue(cameraLocation().x < before.x);
		assertEquals(before.distance(middle), cameraLocation().distance(middle), 0.1f);
	}

	@Test
	void should_zoom_to_the_mouse() throws Exception {
		startGame();
		move(700, 300, 0);
		Vector3f under = groundAt(700, 300);
		float height = cameraLocation().y;
		move(700, 300, 120);

		assertEquals(height * 0.85f, cameraLocation().y, 0.1f);
		assertClose(under, groundAt(700, 300));
	}

	@Test
	void should_go_back_to_the_menu_and_start_another_game() throws Exception {
		startGame();
		key(true);
		key(false);
		waitForMenu(0);
		assertTrue(planets().isEmpty());

		startGame();
		Vector3f grabbed = groundAt(700, 300);
		move(700, 300, 0);
		button(MouseInput.BUTTON_LEFT, true, 700, 300);
		move(760, 350, 0);
		assertClose(grabbed, groundAt(760, 350));
	}

	@Test
	void should_show_the_clicked_planet_until_empty_space_is_clicked() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().containsAll(List.of("Red", "Population", "1000.00", "View planet")));
		assertTrue(isMarked());

		int[] empty = emptyPlace();
		click(empty[0], empty[1]);
		waitUntil(() -> menuTexts().equals(MAP));
		assertFalse(isMarked());
	}

	@Test
	void should_close_the_planet_before_the_game() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("Close"));
		clickOn("Close");
		waitUntil(() -> menuTexts().equals(MAP));

		click(640, 400);
		waitUntil(() -> menuTexts().contains("Close"));
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));
		assertFalse(planets().isEmpty());

		key(true);
		key(false);
		waitForMenu(0);
	}

	@Test
	void should_keep_the_planet_when_its_panel_is_clicked_or_the_map_is_dragged() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("Owner"));
		clickOn("Owner");
		assertTrue(menuTexts().contains("Owner"));

		// lets go over the panel
		Vector3f panel = middleOf("Owner");
		int[] empty = emptyPlace();
		move(empty[0], empty[1], 0);
		button(MouseInput.BUTTON_LEFT, true, empty[0], empty[1]);
		move((int) panel.x, (int) panel.y, 0);
		button(MouseInput.BUTTON_LEFT, false, (int) panel.x, (int) panel.y);
		Vector3f location = cameraLocation();
		move(600, 300, 0);
		assertEquals(location, cameraLocation(), "The map no longer follows the mouse");
		assertTrue(menuTexts().contains("Owner"));

		clickOn("Close");
		waitUntil(() -> menuTexts().equals(MAP));
	}

	/**
	 * As by a tap on a touchpad, or while the computer is busy.
	 */
	@Test
	void should_notice_a_click_shorter_than_a_frame() throws Exception {
		startGame();
		move(640, 400, 0);
		onInput(input -> {
			input.onMouseButtonEvent(new MouseButtonEvent(MouseInput.BUTTON_LEFT, true, 640, 400));
			input.onMouseButtonEvent(new MouseButtonEvent(MouseInput.BUTTON_LEFT, false, 640, 400));
		});
		waitUntil(() -> menuTexts().contains("Owner"));
	}

	@Test
	void should_find_a_planet_close_to_the_mouse() throws Exception {
		startGame();
		for (int i = 0; i < 20; i++) {
			move(640, 400, -120);
		}
		Vector3f seen = onRenderThread(() -> app.getCamera().getScreenCoordinates(
				app.getRootNode().getChild("planets") instanceof Node planets ? planets.getChild(0).getWorldTranslation() : Vector3f.ZERO));
		click((int) seen.x + 6, (int) seen.y);
		waitUntil(() -> menuTexts().contains("Owner"));
	}

	@Test
	void should_show_a_planet_from_close_up_and_go_back_to_the_same_map() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("View planet"));
		Vector3f location = cameraLocation();
		clickOn("View planet");
		waitUntil(() -> menuTexts().containsAll(List.of("Back to map", "Red", "Ship groups", "No ships here")));
		assertTrue(planets().isEmpty());
		assertFalse(menuTexts().contains("View planet"));
		assertTrue(isInScene("globe"));
		assertTrue(isInScene("debug"));

		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("View planet"));
		assertFalse(isInScene("globe"));
		assertTrue(isInScene("debug"));
		assertTrue(isMarked());
		assertEquals(location, cameraLocation());
	}

	@Test
	void should_go_to_a_planet_with_a_double_click_and_step_back_with_escape() throws Exception {
		startGame();
		stopClock();
		click(640, 400);
		click(640, 400);
		waitUntil(() -> menuTexts().contains("Back to map"));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().contains("View planet"));
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));
		assertFalse(planets().isEmpty());
		key(true);
		key(false);
		waitForMenu(0);
	}

	@Test
	void should_turn_and_zoom_the_planet() throws Exception {
		startGame();
		stopClock();
		click(640, 400);
		click(640, 400);
		waitUntil(() -> menuTexts().contains("Back to map"));
		Vector3f before = cameraLocation();

		move(700, 300, 0);
		button(MouseInput.BUTTON_LEFT, true, 700, 300);
		move(800, 300, 0);
		button(MouseInput.BUTTON_LEFT, false, 800, 300);
		Vector3f turned = cameraLocation();
		assertTrue(turned.x < before.x);
		assertEquals(before.length(), turned.length(), 0.01f);

		move(900, 300, 0);
		assertEquals(turned, cameraLocation(), "The button is up");
		move(900, 300, 120);
		assertEquals(before.length() * 0.85f, cameraLocation().length(), 0.01f);
	}

	@Test
	void should_show_the_ships_at_a_planet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race red = game.races().playing().getFirst();
		Planet home = game.planets().all().stream().filter(planet -> planet.owner().filter(red::equals).isPresent()).findFirst().orElseThrow();
		Planet other = game.planets().all().stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		ShipType drone = new ShipType("Drone", new Engines(1.0));
		ShipGroup leaving = new ShipGroup(red, drone, 3);
		game.shipGroups().orbit(new ShipGroup(red, drone, 2), home);
		game.shipGroups().orbit(leaving, home);
		game.shipGroups().launch(leaving, other);
		game.shipGroups().orbit(new ShipGroup(red, drone, 7), other);

		onRenderThread(() -> {
			app.getStateManager().getState(MainMenuViewState.class).setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(new PlayedGame(game, generated.player()), new Autosave(slot)));
		});
		waitForMap();
		onRenderThread(() -> {
			app.getStateManager().getState(GameSessionState.class).showPlanet(home.planetId());
			return true;
		});

		assertTrue(menuTexts().containsAll(List.of("Red: 2 x Drone", "Send...")));
		assertTrue(textStartingWith("Red: 3 x Drone").startsWith("Red: 3 x Drone to " + other.name()));
		assertFalse(menuTexts().contains("Red: 7 x Drone"));
		assertEquals(2, onRenderThread(() -> ((Node) app.getRootNode().getChild("ships")).getChildren().size()));
	}

	/**
	 * The panel opens at the first click, and must not be in the way of the second one.
	 */
	@Test
	void should_notice_a_double_click_where_the_panel_opens() throws Exception {
		waitForMenu();
		// always the same map, because near the edge of a map the camera would stop before the planet is in the corner
		GeneratedGame generated = new GeneratedGame(new GameOptions(5, 10), 1);
		onRenderThread(() -> {
			app.getStateManager().getState(MainMenuViewState.class).setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(new PlayedGame(generated.start(), generated.player()), new Autosave(slot)));
		});
		waitForMap();
		// brings the home planet from the middle to the upper right corner
		move(640, 400, 0);
		button(MouseInput.BUTTON_LEFT, true, 640, 400);
		move(1150, 700, 0);
		button(MouseInput.BUTTON_LEFT, false, 1150, 700);

		stopClock();
		click(1150, 700);
		assertTrue(menuTexts().contains("View planet"));
		click(1150, 700);
		waitUntil(() -> menuTexts().contains("Back to map"));
	}

	@Test
	void should_end_the_turn_and_keep_the_planet_open() throws Exception {
		startGame();
		int planets = planets().size();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("View planet"));
		Vector3f location = cameraLocation();

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 2"));
		assertEquals(planets, planets().size());
		assertTrue(menuTexts().contains("View planet"));
		assertTrue(isMarked());
		assertEquals(location, cameraLocation());

		clickOn("Close");
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));
	}

	@Test
	void should_let_opponents_give_orders_when_the_turn_ends() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race green = game.races().playing().getLast();
		play(game, generated);
		assertTrue(onRenderThread(() -> green.shipTypes().all().isEmpty()));

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));

		assertFalse(onRenderThread(() -> green.shipTypes().all().isEmpty()));
	}

	@Test
	void should_name_the_icon_under_the_mouse() throws Exception {
		startGame();
		click(640, 400);
		waitUntil(() -> menuTexts().contains("View planet"));
		for (String name : List.of("Planet list", "Create ship design", "Ship designs", "Ship groups", "Report of the last turn")) {
			assertFalse(menuTexts().contains(name));
		}

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Planet list"));
		assertTrue(menuTexts().contains("View planet"), "A click on the menu isn't one on the map");

		move(640, 400, 0);
		waitUntil(() -> !menuTexts().contains("Planet list"));
	}

	@Test
	void should_open_the_report_when_the_player_is_attacked() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Planet home = homeOf(game.races().playing().getFirst(), game);
		play(game, generated);

		clickOnIcon(4);
		waitUntil(() -> menuTexts().containsAll(List.of("Report of turn 0", "Nothing to report")));
		clickOn("Close");
		waitUntil(() -> menuTexts().equals(MAP));
		clickOn("End turn");
		waitUntil(() -> menuTexts().equals(List.of("Turn 1", "Undo", "End turn")));

		// it takes the place of a list that is open
		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Population"));
		ShipType bomber = new ShipType("Bomber", new Engines(10.0), new Weapons(1, 10.0), new Shields(), new CargoBay(0.0));
		Race green = game.races().playing().getLast();
		green.shipTypes().add(bomber);
		game.shipGroups().orbit(new ShipGroup(green, bomber, 1), home);
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Report of turn 2"));
		assertFalse(menuTexts().contains("Population"));
		clickOn(textStartingWith("Green bombed Red"));
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));

		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("View planet"));
		assertTrue(menuTexts().contains("Report of turn 2"));
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));

		// it is still there after a restart
		stop();
		startWithoutWindow();
		waitUntil(() -> menuTexts().contains("Continue game (turn 2)"));
		clickOn("Continue game (turn 2)");
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));
		clickOnIcon(4);
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.startsWith("Green bombed Red")));
	}

	@Test
	void should_not_end_turns_when_the_game_is_over() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext started = generated.start();
		GameContext over = new GameContext(started.map(), started.races(), started.planets(), started.shipGroups(), started.productions(),
				started.turn(), new Victory(new NoVictory(), true, List.of()));
		onRenderThread(() -> {
			app.getStateManager().getState(MainMenuViewState.class).setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(new PlayedGame(over, generated.player()), new Autosave(slot)));
		});
		waitUntil(() -> menuTexts().contains("No race is left in turn 0, so nobody has won."));
		clickOn("Look at the map");
		waitUntil(() -> menuTexts().equals(List.of("Game over in turn 0", "Undo", "End turn")));
		assertFalse(onRenderThread(() -> labels().stream().filter(label -> "End turn".equals(label.getText()))
				.map(Button.class::cast).findFirst().orElseThrow().isEnabled()));
	}

	@Test
	void should_tell_once_that_the_player_is_out_and_then_who_has_won() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
		GameContext game = generated.start();
		Race red = game.races().playing().getFirst();
		Race green = game.races().playing().get(1);
		Race blue = game.races().playing().getLast();
		play(game, generated);

		// the race without anything leaves at the start of the next turn
		destroy(red, game);
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("You are out of the game"));
		clickOn("Keep watching");
		waitUntil(() -> !menuTexts().contains("You are out of the game"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 2"));
		assertFalse(menuTexts().contains("You are out of the game"), "It is told only once");

		destroy(blue, game);
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("You have lost"));
		assertTrue(textStartingWith(green.raceId().value()).startsWith("Green won in turn 3, with 100.0% of all votes"));

		// Escape closes the message first, and only then leaves the game
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(List.of("Game over in turn 3", "Undo", "End turn")));
		key(true);
		key(false);
		waitForMenu(3);
	}

	private void destroy(Race race, GameContext game) throws Exception {
		onRenderThread(() -> {
			for (Planet planet : game.planets().ownedBy(race)) {
				planet.clear();
				game.productions().abandon(planet);
			}
			game.shipGroups().removeAllOf(race);
			return true;
		});
	}

	private void clickOnIcon(int number) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label icon = labels().stream().filter(IconButton.class::isInstance).toList().get(number);
			return icon.getWorldTranslation().add(icon.getSize().x / 2f, -icon.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	@Test
	void should_design_a_ship() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		int before = player.shipTypes().size();
		onRenderThread(() -> {
			app.getStateManager().getState(MainMenuViewState.class).setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(new PlayedGame(game, generated.player()), new Autosave(slot)));
		});
		waitUntil(() -> menuTexts().equals(MAP));
		clickOnIcon(1);
		waitUntil(() -> menuTexts().containsAll(List.of("New ship design", "Give the design a name", "With your tech levels")));
		assertTrue(planets().isEmpty());
		assertTrue(isInScene("nozzle") && isInScene("debug"));
		assertFalse(isInScene("barrels"));
		clickOn("Save design");
		assertEquals(before, player.shipTypes().size(), "The button is disabled");

		Vector3f location = cameraLocation();
		Vector3f name = fieldMiddle(0);
		click((int) name.x, (int) name.y);
		type("Mice");
		waitUntil(() -> !menuTexts().contains("Give the design a name"));
		// the first is for the engines, the second for the guns
		clickOnStep("+", 1);
		waitUntil(() -> menuTexts().contains("Guns need a caliber of at least 1"));
		clickOnStep("+", 2);
		waitUntil(() -> isInScene("barrels"));
		waitUntil(() -> menuTexts().containsAll(List.of("Mass", "2.00")));
		assertEquals(location, cameraLocation(), "Typing and clicking don't move the camera");

		clickOn("Save design");
		waitUntil(() -> menuTexts().contains("Mice is saved"));
		assertEquals(before + 1, player.shipTypes().size());
		assertEquals(1, player.shipType("Mice").weapons().guns());
		clickOn("Save design");
		waitUntil(() -> menuTexts().contains("Ship type Mice is already defined"));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));
		assertFalse(isInScene("nozzle"));
		assertFalse(planets().isEmpty());

		clickOnIcon(1);
		waitUntil(() -> isInScene("barrels"));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("Turn 0"));
	}

	@Test
	void should_find_planets_in_the_list() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet foreign = game.planets().ownedBy(game.races().playing().getLast()).getFirst();
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0))), foreign);
		play(game, generated);

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Planets: " + game.planets().ownedBy(player).size()));
		assertFalse(menuTexts().contains("Green"));
		assertTrue(menuTexts().stream().anyMatch(text -> text.strip().startsWith("Capital: +")));

		float height = cameraLocation().y;
		Vector3f title = middleOf("Population");
		move((int) title.x, (int) title.y, 120);
		// on its text, because the rest of its width takes no clicks
		Vector3f others = onRenderThread(() -> labels().stream().filter(label -> "Planets of others too".equals(label.getText())).findFirst().orElseThrow()
				.getWorldTranslation().add(40f, -12f, 0f));
		click((int) others.x, (int) others.y);
		waitUntil(() -> menuTexts().contains("Planets: " + (game.planets().ownedBy(player).size() + 1)));
		assertEquals(height, cameraLocation().y, 0.01f, "The wheel is for the list there");

		clickOn(foreign.name());
		waitUntil(() -> menuTexts().contains("Planet " + foreign.name()));
		assertTrue(isMarked());
		assertClose(new MapPosition(foreign.coordinates()).vector(), groundAt(640, 400));

		// the planet closes first, then the list
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("View planet"));
		assertTrue(menuTexts().contains("Population"));
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(MAP));

		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Population"));
		clickOnIcon(0);
		waitUntil(() -> !menuTexts().contains("Population"));
	}

	@Test
	void should_find_ships_in_the_list() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		play(game, generated);

		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("No ships"));
		clickOn("Close");
		waitUntil(() -> menuTexts().equals(MAP));

		// slow, because almost all of it is cargo bay
		ShipGroup snail = new ShipGroup(player, new ShipType("Snail", new Engines(1.0), new CargoBay(99.0)), 1);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		game.shipGroups().orbit(snail, home);
		game.shipGroups().launch(snail, homeOf(game.races().playing().getLast(), game));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));

		// the lists are in the same corner, so only one is open
		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Population"));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().containsAll(List.of("Ship groups: 2", "Hauler", "On the way")));
		assertFalse(menuTexts().contains("Population"));

		clickOn("Snail");
		waitUntil(this::isMarked);
		assertFalse(menuTexts().contains("View planet"));
		Vector3f before = ring();
		assertClose(before, groundAt(640, 400));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 2"));
		assertTrue(before.distance(ring()) > 0.1f, "The ring follows the ships");
		key(true);
		key(false);
		waitUntil(() -> menuTexts().equals(List.of("Turn 2", "Undo", "End turn")));
		assertFalse(isMarked());

		// at home there are others too, but the chosen ones stay chosen
		ShipGroup mice = new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 7);
		game.shipGroups().orbit(mice, home);
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 3"));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Mice"));
		clickOn("Mice");
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));
		assertClose(new MapPosition(home.coordinates()).vector(), groundAt(640, 400));
		clickOn("View planet");
		waitUntil(() -> isEnabled("Send..."));
		assertEquals("7", fieldTexts().getFirst());
	}

	private Vector3f ring() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("selection").getWorldTranslation().clone());
	}

	@Test
	void should_look_at_ship_designs_copy_and_remove_them() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().all().forEach(player.shipTypes()::remove);
		play(game, generated);

		clickOnIcon(2);
		waitUntil(() -> menuTexts().contains("No ship designs yet"));
		assertFalse(isInScene("nozzle"));
		assertFalse(menuTexts().contains("With your tech levels"));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));

		ShipType mice = new ShipType("Mice", new Engines(2.5));
		player.shipTypes().add(HAULER);
		player.shipTypes().add(mice);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), homeOf(player, game));
		clickOnIcon(2);
		waitUntil(() -> menuTexts().containsAll(List.of("Hauler: 5 ships", "Mice", "With your tech levels")));
		assertTrue(isInScene("nozzle"));
		assertFalse(isEnabled("Remove"), "There are such ships");

		clickOn("Mice");
		waitUntil(() -> isEnabled("Remove"));
		assertTrue(menuTexts().contains("2.50"));
		clickOn("Copy...");
		waitUntil(() -> menuTexts().containsAll(List.of("New ship design", "Give the design a name")));
		assertTrue(onRenderThread(() -> fieldTexts().contains("2.5")));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));

		clickOnIcon(2);
		waitUntil(() -> isEnabled("Remove"));
		clickOn("Remove");
		waitUntil(() -> !menuTexts().contains("Mice"));
		assertEquals(List.of(HAULER), player.shipTypes().all());
		assertTrue(menuTexts().contains("Hauler"), "The other one is chosen now");
	}

	private List<String> fieldTexts() {
		List<String> result = new ArrayList<>();
		app.getGuiNode().depthFirstTraversal(spatial -> {
			if (spatial instanceof TextField field) {
				result.add(field.getText());
			}
		});
		return result;
	}

	@Test
	void should_choose_what_a_planet_makes() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().add(new ShipType("Mice", new Engines(1.0)));
		Planet home = homeOf(player, game);
		play(game, generated);
		click(640, 400);
		waitUntil(() -> menuTexts().containsAll(List.of("Produces", "Capital")));
		clickOn("View planet");
		waitUntil(() -> menuTexts().contains("Production next turn"));
		Vector3f location = cameraLocation();

		Vector3f row = middleOf(textStartingWith("Research engines: +"));
		move((int) row.x, (int) row.y, 120);
		assertEquals(location, cameraLocation(), "The wheel belongs to the list");
		clickOn(textStartingWith("Research engines: +"));
		waitUntil(() -> menuTexts().contains("Research engines"));
		assertEquals(new Product.TechLevelsOf(Tech.ENGINES), product(home, game));
		clickOn(textStartingWith("Mice: "));
		waitUntil(() -> menuTexts().contains("Mice"));
		assertEquals(new Product.ShipsOf(player.shipType("Mice")), product(home, game));
		assertEquals(location, cameraLocation(), "Choosing doesn't move the camera");

		Production chosen = onRenderThread(() -> game.productions().atPlanet(home).orElseThrow());
		clickOn(textStartingWith("Mice: "));
		assertSame(chosen, onRenderThread(() -> game.productions().atPlanet(home).orElseThrow()), "The unfinished ship stays");

		clickOn("Back to map");
		waitUntil(() -> menuTexts().containsAll(List.of("View planet", "Mice")));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		clickOn("View planet");
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.matches("Red: \\d+ x Mice")));
	}

	@Test
	void should_not_decide_for_planets_of_others() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Planet mine = homeOf(game.races().playing().getFirst(), game);
		Planet other = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(game.races().playing().getFirst(), new ShipType("Mice", new Engines(1.0))), other);
		play(game, generated);

		showPlanet(mine);
		assertTrue(menuTexts().contains("Production next turn"));
		showPlanet(other);
		assertFalse(menuTexts().contains("Production next turn"));
		assertTrue(menuTexts().contains("Produces"));
		showPlanet(mine);
		assertTrue(menuTexts().contains("Production next turn"));
	}

	@Test
	void should_send_some_ships_and_change_the_mind() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet near = game.planets().ownedBy(player).stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		Planet far = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Send..."));
		assertFalse(isEnabled("Let them stay"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOn("Send...");
		waitUntil(() -> menuTexts().containsAll(List.of("Send 3 x Mice", "Cancel")));
		assertFalse(menuTexts().contains("End turn"));
		assertTrue(onRenderThread(() -> !((Node) app.getRootNode().getChild("reach")).getChildren().isEmpty()));

		clickOnPlanet(far);
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.startsWith("Planet #%s is too far away".formatted(far.name()))));
		assertEquals(0, onRenderThread(() -> game.shipGroups().launched().size()));

		key(true);
		key(false);
		waitUntil(() -> menuTexts().contains("Red: 5 x Mice"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOn("Send...");
		waitUntil(() -> menuTexts().contains("Send 3 x Mice"));
		clickOnPlanet(near);
		waitUntil(() -> menuTexts().contains("End turn"));
		assertEquals(List.of(near), onRenderThread(() -> game.shipGroups().launched().stream().map(Launched::destination).toList()));
		assertTrue(isInScene("route"));
		assertFalse(isInScene("travelling ship"), "They are still at the planet");
		assertTrue(onRenderThread(() -> ((Node) app.getRootNode().getChild("reach")).getChildren().isEmpty()));

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 2 x Mice"));
		clickOn(textStartingWith("Red: 3 x Mice to " + near.name()));
		waitUntil(() -> isEnabled("Let them stay"));
		clickOn("Let them stay");
		waitUntil(() -> menuTexts().contains("Red: 3 x Mice"));
		assertEquals(0, onRenderThread(() -> game.shipGroups().launched().size()));
		clickOn("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		assertFalse(isInScene("route"));
	}

	@Test
	void should_form_a_fleet_and_send_it() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet near = game.planets().ownedBy(player).stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), home);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 2), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("In no fleet"));
		clickOnStep("-", 0);
		clickOnButton("New fleet");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 4 x Mice in Fleet 1", "Red: 1 x Mice", "Fleet 1: 4 ships")));

		typeName(onRenderThread(() -> fieldTexts().indexOf("Fleet 1")), "Strike");
		clickOnButton("Rename fleet");
		waitUntil(() -> menuTexts().contains("Strike: 4 ships"));

		clickOn("Red: 2 x Hauler");
		waitUntil(() -> menuTexts().contains("Join Strike"));
		clickOnButton("Join Strike");
		waitUntil(() -> menuTexts().contains("Strike: 6 ships"));

		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 6"));
		clickOnButton("Send...");
		waitUntil(() -> menuTexts().contains("Send Strike"));
		clickOnPlanet(near);
		waitUntil(() -> menuTexts().contains("End turn"));
		assertEquals(List.of(near, near), onRenderThread(() -> game.shipGroups().launched().stream().map(Launched::destination).toList()));
		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Strike"));
		clickOnIcon(3);

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 1 x Mice"));
		clickOn(textStartingWith("Red: 2 x Hauler in Strike to " + near.name()));
		waitUntil(() -> isEnabled("Let them stay"));
		clickOnButton("Let them stay");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 2 x Hauler in Strike", "Red: 4 x Mice in Strike")));

		clickOnStep("-", 0);
		clickOnButton("Take out");
		waitUntil(() -> menuTexts().containsAll(List.of("In no fleet", "Red: 1 x Hauler", "Red: 1 x Hauler in Strike")));
		clickOn("Red: 4 x Mice in Strike");
		waitUntil(() -> menuTexts().contains("Strike: 5 ships"));
		clickOnButton("Break up");
		waitUntil(() -> menuTexts().contains("Red: 4 x Mice") && menuTexts().stream().noneMatch(text -> text.contains(" in Strike")));
	}

	@Test
	void should_give_orders_to_a_whole_fleet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		home.unloadMaterials(new Materials(100.0));
		ShipGroup small = new ShipGroup(player, HAULER, 2);
		ShipGroup large = new ShipGroup(player, HAULER, 3);
		ShipType mice = new ShipType("Mice", new Engines(1.0));
		ShipGroup guard = new ShipGroup(player, mice, 4);
		player.shipTypes().add(HAULER);
		player.shipTypes().add(mice);
		player.research(Tech.ENGINES, 0.5);
		for (ShipGroup group : List.of(small, large, guard)) {
			game.shipGroups().orbit(group, home);
			game.shipGroups().joinFleet(group, group == guard ? "Guard" : "Convoy");
		}
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().containsAll(List.of("Convoy: 5 ships", "Whole fleet")));
		assertFalse(menuTexts().contains("all 5"));
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 5"));
		assertFalse(isEnabled("Take out"));

		clickOnButton("Materials");
		waitUntil(() -> menuTexts().contains("Undo loading Convoy"));
		assertTrue(onRenderThread(() -> small.cargo().quantity() > 0.0 && large.cargo().quantity() > 0.0));
		assertTrue(menuTexts().contains("all 5"), "The box stays ticked");
		clickOnButton("Unload");
		waitUntil(() -> menuTexts().contains("Undo unloading Convoy"));
		assertEquals(0.0, onRenderThread(() -> small.cargo().quantity() + large.cargo().quantity()));

		clickOnButton("Upgrade");
		waitUntil(() -> menuTexts().contains("Undo upgrading Convoy"));
		assertTrue(onRenderThread(() -> small.techLevels().engines().value() > 1.0 && large.techLevels().engines().value() > 1.0));
		clickOnButton("Undo upgrading Convoy");
		waitUntil(() -> menuTexts().contains("Undo unloading Convoy"));

		clickOn("Red: 4 x Mice in Guard");
		waitUntil(() -> menuTexts().contains("Guard: 4 ships") && !menuTexts().contains("all 5"));
		assertFalse(menuTexts().contains("all 4"), "Another fleet is another choice");
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 4"));
		clickOnButton("Join Convoy");
		waitUntil(() -> menuTexts().contains("Convoy: 9 ships"));

		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 9"));
		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		assertTrue(textStartingWith("Scrap Convoy (9 ships)?").contains("materials"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().containsAll(List.of("No ships here", "Undo scrapping Convoy")));
	}

	private void tickWholeFleet() throws Exception {
		clickOnBox("Whole fleet");
	}

	/**
	 * On its text, because the rest of its width takes no clicks.
	 */
	private void clickOnBox(String text) throws Exception {
		Vector3f box = onRenderThread(() -> labels().stream().filter(label -> text.equals(label.getText())).findFirst().orElseThrow()
				.getWorldTranslation().add(40f, -12f, 0f));
		click((int) box.x, (int) box.y);
	}

	@Test
	void should_give_ships_and_a_fleet_away() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet foreign = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0)), 5), foreign);
		play(game, generated);

		showPlanet(foreign);
		waitUntil(() -> isEnabled("Give..."));
		clickOnStep("-", 0);
		clickOnButton("Give...");
		waitUntil(() -> menuTexts().containsAll(List.of("Green (War)", "Keep them")));
		clickOnButton("Keep them");
		waitUntil(() -> !menuTexts().contains("Green (War)"));

		clickOnButton("Give...");
		waitUntil(() -> menuTexts().contains("Green (War)"));
		clickOnButton("Green (War)");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 1 x Mice", "Green: 4 x Mice")));

		clickOnButton("New fleet");
		waitUntil(() -> menuTexts().contains("Fleet 1: 1 ship"));
		tickWholeFleet();
		waitUntil(() -> menuTexts().contains("all 1"));
		clickOnButton("Give...");
		waitUntil(() -> menuTexts().contains("Give Fleet 1 (1 ship) away? They change owner at once, with cargo and design."));
		clickOnButton("Green (War)");
		// nobody is left to see the planet
		waitUntil(() -> menuTexts().contains("End turn"));
		assertTrue(onRenderThread(() -> game.shipGroups().all().stream().noneMatch(state -> state.group().owner().equals(player))));
	}

	@Test
	void should_show_ships_between_planets() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		// slow, because almost all of it is cargo bay
		ShipGroup slow = new ShipGroup(player, new ShipType("Snail", new Engines(1.0), new CargoBay(99.0)), 1);
		game.shipGroups().orbit(slow, home);
		game.shipGroups().launch(slow, homeOf(game.races().playing().getLast(), game));
		play(game, generated);
		assertFalse(isInScene("travelling ship"));

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertTrue(isInScene("travelling ship") && isInScene("route"));
	}

	@Test
	void should_load_some_ships_and_unload_them() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		home.unloadMaterials(new Materials(100.0));
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Materials"));
		assertFalse(isEnabled("Unload"));
		assertFalse(isEnabled("Capital"));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		clickOnButton("Materials");
		waitUntil(() -> menuTexts().contains("Red: 2 x Hauler"));
		assertTrue(textStartingWith("Red: 3 x Hauler (").endsWith(" materials)"));

		// the loaded ones are chosen now
		waitUntil(() -> isEnabled("Unload"));
		clickOnButton("Unload");
		waitUntil(() -> menuTexts().contains("Red: 3 x Hauler"));
		assertEquals(100.0, onRenderThread(() -> home.materials().quantity()), 1e-6);
	}

	@Test
	void should_join_equal_ship_groups() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		for (int ships = 1; ships <= 3; ships++) {
			game.shipGroups().orbit(new ShipGroup(player, HAULER, ships), home);
		}
		ShipGroup loaded = new ShipGroup(player, HAULER, 1);
		loaded.load(new Materials(1.0));
		game.shipGroups().orbit(loaded, home);
		play(game, generated);

		clickOnIcon(3);
		waitUntil(() -> menuTexts().contains("Ship groups: 4"));
		// the last of the equal ones, which is gone afterwards
		clickOn("3");
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));
		assertTrue(isEnabled("Join equal groups"));
		clickOnButton("Join equal groups");
		waitUntil(() -> menuTexts().containsAll(List.of("Ship groups: 2", "6", "   1.00 materials")));
		assertFalse(isEnabled("Join equal groups"));

		clickOn("View planet");
		waitUntil(() -> menuTexts().contains("Red: 6 x Hauler"));
	}

	@Test
	void should_scrap_ships_after_asking() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		double materials = home.materials().quantity();
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Scrap..."));
		clickOnStep("-", 0);
		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.startsWith("Scrap 4 x Hauler?")));
		assertFalse(menuTexts().contains("Upgrade"));
		clickOnButton("Keep them");
		waitUntil(() -> !menuTexts().contains("Scrap them") && menuTexts().contains("Upgrade"));

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnStep("-", 0);
		waitUntil(() -> !menuTexts().contains("Scrap them"));
		assertEquals(1, game.shipGroups().size(), "It was about other ships, so nothing happened");

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().contains("Red: 2 x Hauler"));
		assertEquals(materials + 3 * HAULER.mass(), onRenderThread(() -> home.materials().quantity()), 1e-6);
		assertFalse(menuTexts().contains("Scrap them"));

		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().contains("No ships here"));
		assertFalse(menuTexts().contains("Scrap..."));
	}

	@Test
	void should_only_show_what_the_player_can_see() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Race other = game.races().playing().getLast();
		Planet home = homeOf(player, game);
		Planet foreign = homeOf(other, game);
		// slow, because almost all of it is cargo bay
		ShipGroup snail = new ShipGroup(other, new ShipType("Snail", new Engines(1.0), new CargoBay(99.0)), 2);
		game.shipGroups().orbit(snail, foreign);
		game.shipGroups().launch(snail, home);
		play(game, generated);
		assertFalse(isInScene("route"), "Nobody knows yet that they will start");

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertTrue(isInScene("unknown ships") && isInScene("approach"));
		assertFalse(isInScene("travelling ship"));

		clickOnIcon(3);
		waitUntil(() -> menuTexts().containsAll(List.of("Unknown ships are coming to you", "#" + foreign.name(), "200.00")));
		clickOn("#" + foreign.name());
		waitUntil(() -> menuTexts().contains("Planet " + home.name()));
		assertTrue(isEnabled("View planet"));

		// the list and the info could cover the planet
		clickOnIcon(3);
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("View planet"));
		clickOnPlanet(foreign);
		waitUntil(() -> menuTexts().containsAll(List.of("Planet #" + foreign.name(), "unknown")));
		assertFalse(isEnabled("View planet"));
		assertFalse(menuTexts().contains("Population"));
	}

	@Test
	void should_make_peace_and_give_votes_away() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Race other = game.races().playing().getLast();
		play(game, generated);

		clickOnIcon(5);
		waitUntil(() -> menuTexts().containsAll(List.of("Diplomacy", "Click on a race to decide about it.")));
		assertFalse(isEnabled("Peace"));
		assertFalse(isEnabled("Give votes"));

		clickOn(other.raceId().value());
		waitUntil(() -> isEnabled("Peace"));
		assertFalse(isEnabled("War"));
		clickOnButton("Peace");
		waitUntil(() -> isEnabled("War"));
		assertFalse(isEnabled("Peace"));
		assertFalse(onRenderThread(() -> player.atWarWith(other)));
		assertTrue(onRenderThread(() -> other.atWarWith(player)));

		clickOnButton("Give votes");
		waitUntil(() -> !isEnabled("Give votes"));
		assertEquals(other.raceId(), onRenderThread(player::votesFor));
		clickOn("Undo");
		waitUntil(() -> isEnabled("Give votes"));
		assertFalse(isEnabled("Peace"), "Only the last order is taken back");

		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertTrue(menuTexts().contains("Diplomacy"));
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("Diplomacy"));
	}

	@Test
	void should_create_a_science_research_it_and_remove_it() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		play(game, generated);

		clickOnIcon(6);
		waitUntil(() -> menuTexts().containsAll(List.of("New science", "Create")));
		assertFalse(isEnabled("Copy"));
		assertFalse(isEnabled("Remove"));
		clickOnButton("Create");
		waitUntil(() -> menuTexts().contains("Type a name first"));

		typeName(0, "Fleet tech");
		// more engines, no cargo
		clickOnStep("+", 0);
		clickOnStep("-", 3);
		clickOnButton("Create");
		waitUntil(() -> menuTexts().containsAll(List.of("Fleet tech", "50.0%", "25.0%", "0.0%")));
		assertFalse(menuTexts().contains("Type a name first"));
		assertEquals(List.of("", "1", "1", "1", "1"), onRenderThread(this::fieldTexts));
		clickOnButton("Copy");
		waitUntil(() -> fieldTexts().equals(List.of("", "2", "1", "1", "0")));
		typeName(0, "Fleet tech");
		clickOnButton("Create");
		waitUntil(() -> menuTexts().contains("Science Fleet tech is already defined"));

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));
		clickOn(textStartingWith("Research Fleet tech: +"));
		waitUntil(() -> menuTexts().contains("Research Fleet tech"));
		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("New science"));
		assertFalse(isEnabled("Remove"), "A planet researches it");
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		TechLevels levels = onRenderThread(player::techLevels);
		assertEquals(2.0 * (levels.weapons().value() - 1.0), levels.engines().value() - 1.0, 1e-9);
		assertEquals(1.0, levels.cargo().value());

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));
		clickOn(textStartingWith("Materials: +"));
		waitUntil(() -> product(home, game).equals(new Product.RawMaterials()));
		clickOnButton("Back to map");
		waitUntil(() -> isEnabled("Remove"));
		clickOnButton("Remove");
		waitUntil(() -> !menuTexts().contains("Fleet tech"));
		assertEquals(0, onRenderThread(player.sciences()::size));
		clickOn("Undo");
		waitUntil(() -> menuTexts().contains("Fleet tech"));
		key(true);
		key(false);
		waitUntil(() -> !menuTexts().contains("Sciences") && !menuTexts().contains("New science"));
	}

	@Test
	void should_set_a_cargo_route_and_end_it() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet near = game.planets().ownedBy(player).stream().filter(planet -> !planet.equals(home)).findFirst().orElseThrow();
		home.unloadMaterials(new Materials(100.0));
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> isEnabled("Cargo routes..."));
		clickOnButton("Cargo routes...");
		waitUntil(() -> menuTexts().containsAll(List.of("Cargo routes", "Colonists", "Empty ships")));
		assertFalse(menuTexts().contains("Production next turn"));
		assertFalse(isEnabled("End"));

		// for materials
		clickOnStep("Set...", 2);
		waitUntil(() -> menuTexts().containsAll(List.of("Cargo route: Materials", "Cancel")));
		clickOnPlanet(home);
		waitUntil(() -> menuTexts().contains("Choose another planet, because the route starts here"));
		clickOnPlanet(near);
		waitUntil(() -> menuTexts().containsAll(List.of("to " + near.name(), "Undo route: Materials")));
		assertEquals(List.of(near), onRenderThread(() -> game.routes().from(home).stream().map(galaxy.context.Route::destination).toList()));

		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		assertTrue(isInScene("cargo route"));
		onRenderThread(() -> {
			game.shipGroups().orbit(new ShipGroup(player, HAULER, 1), home);
			return true;
		});
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertTrue(onRenderThread(() -> game.shipGroups().atPlanet(home).isEmpty()), "The ships have left by themselves");

		showPlanet(home);
		waitUntil(() -> isEnabled("End"));
		clickOnStep("End", 2);
		waitUntil(() -> !isEnabled("End"));
		clickOnButton("Production...");
		waitUntil(() -> menuTexts().contains("Production next turn"));
		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		assertFalse(isInScene("cargo route"));
	}

	@Test
	void should_take_orders_back() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		player.shipTypes().add(HAULER);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);
		assertFalse(isEnabled("Undo"));

		showPlanet(home);
		waitUntil(() -> isEnabled("Scrap..."));
		assertTrue(menuTexts().stream().noneMatch(text -> text.startsWith("Undo")));
		typeName(0, "Earth");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().containsAll(List.of("Planet Earth", "Undo renaming planet Earth")));
		clickOnButton("Scrap...");
		waitUntil(() -> menuTexts().contains("Scrap them"));
		clickOnButton("Scrap them");
		waitUntil(() -> menuTexts().containsAll(List.of("No ships here", "Undo scrapping 5 x Hauler")));

		clickOnButton("Undo scrapping 5 x Hauler");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 5 x Hauler", "Planet Earth", "Undo renaming planet Earth")));
		clickOnButton("Back to map");
		waitUntil(() -> isEnabled("Undo"));
		Vector3f undo = middleOf("Undo");
		move((int) undo.x, (int) undo.y, 0);
		waitUntil(() -> menuTexts().contains("Undo renaming planet Earth"));
		clickOn("Undo");
		waitUntil(() -> !isEnabled("Undo"));
		assertFalse(menuTexts().contains("Undo renaming planet Earth"));
		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Planet " + home.planetId().value()));

		// the orders of an earlier turn stay
		typeName(0, "Mars");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Planet Mars"));
		clickOnButton("Back to map");
		waitUntil(() -> isEnabled("Undo"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		assertFalse(isEnabled("Undo"));
	}

	@Test
	void should_rename_a_planet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet home = homeOf(player, game);
		Planet other = homeOf(game.races().playing().getLast(), game);
		game.shipGroups().orbit(new ShipGroup(player, new ShipType("Mice", new Engines(1.0))), other);
		play(game, generated);

		showPlanet(other);
		waitUntil(() -> menuTexts().contains("Planet " + other.name()));
		assertFalse(menuTexts().contains("Rename"), "It isn't the player's");
		clickOnButton("Back to map");

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Rename"));
		typeName(0, other.name());
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Planet name %s is already in use".formatted(other.name())));
		typeName(0, "Earth");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Planet Earth"));
		assertTrue(menuTexts().stream().noneMatch(text -> text.contains("already in use")));
		assertTrue(onRenderThread(() -> home.isNamed("Earth")));

		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		clickOnIcon(0);
		waitUntil(() -> menuTexts().contains("Earth"));
		clickOnIcon(0);

		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Rename"));
		typeName(0, "W".repeat(15));
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Planet " + "W".repeat(15)));
		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		clickOnIcon(0);
		waitUntil(() -> menuTexts().stream().anyMatch(text -> text.matches("W+\\.\\.\\.")));
	}

	@Test
	void should_rename_a_ship_design() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().all().forEach(player.shipTypes()::remove);
		player.shipTypes().add(HAULER);
		player.shipTypes().add(new ShipType("Mice", new Engines(2.5)));
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), homeOf(player, game));
		play(game, generated);

		clickOnIcon(2);
		waitUntil(() -> menuTexts().containsAll(List.of("Hauler: 5 ships", "Mice", "Rename")));
		typeName(0, "Mice");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().contains("Ship type Mice is already defined with a different design"));
		typeName(0, "Truck");
		press(KeyInput.KEY_RETURN);
		// it is behind the other one now, and still chosen
		waitUntil(() -> menuTexts().containsAll(List.of("Truck: 5 ships", "Truck", "Mice")));
		assertEquals(List.of("Truck"), onRenderThread(this::fieldTexts));
		assertEquals("Truck", onRenderThread(() -> game.shipGroups().all().getFirst().group().type().name()));
	}

	/**
	 * Replaces what is in a field.
	 */
	private void typeName(int field, String name) throws Exception {
		Vector3f middle = fieldMiddle(field);
		click((int) middle.x, (int) middle.y);
		press(KeyInput.KEY_END);
		for (int left = onRenderThread(() -> fieldTexts().get(field).length()); left > 0; left--) {
			press(KeyInput.KEY_BACK);
		}
		type(name);
	}

	private void press(int key) throws Exception {
		onInput(input -> {
			input.onKeyEvent(new KeyInputEvent(key, '\0', true, false));
			input.onKeyEvent(new KeyInputEvent(key, '\0', false, false));
		});
	}

	@Test
	void should_upgrade_some_ships() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		player.shipTypes().add(HAULER);
		Planet home = homeOf(player, game);
		game.shipGroups().orbit(new ShipGroup(player, HAULER, 5), home);
		play(game, generated);

		showPlanet(home);
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 5 x Hauler", "Engines", "Cargo", "1.00")));
		assertFalse(menuTexts().contains("Weapons"));
		assertFalse(isEnabled("Upgrade"), "Nothing has been researched yet");
		clickOnButton("Back to map");
		onRenderThread(() -> {
			player.research(Tech.ENGINES, 1.0);
			return true;
		});

		showPlanet(home);
		// 5 ships, for each half of the engines' 10 of mass
		waitUntil(() -> menuTexts().containsAll(List.of("1.00 to 2.00", "250.00")));
		clickOnStep("-", 0);
		clickOnStep("-", 0);
		waitUntil(() -> menuTexts().contains("150.00"));
		clickOnButton("Upgrade");
		waitUntil(() -> menuTexts().containsAll(List.of("Red: 2 x Hauler", "Red: 3 x Hauler, in upgrade", "2.00")));
		waitUntil(() -> !isEnabled("Send...") && !isEnabled("Upgrade"));

		clickOnButton("Back to map");
		waitUntil(() -> menuTexts().contains("End turn"));
		clickOn("End turn");
		waitUntil(() -> menuTexts().contains("Turn 1"));
		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Red: 3 x Hauler"));
		waitUntil(() -> isEnabled("Send..."));
	}

	@Test
	void should_settle_a_free_planet() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Race player = game.races().playing().getFirst();
		Planet free = game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow();
		ShipGroup settlers = new ShipGroup(player, HAULER);
		settlers.load(new Colonists(1.0));
		game.shipGroups().orbit(settlers, free);
		play(game, generated);

		showPlanet(free);
		waitUntil(() -> isEnabled("Unload"));
		assertFalse(menuTexts().contains("Production next turn"));
		float line = onRenderThread(() -> labels().stream().filter(label -> label.getText().startsWith("Red: 1 x Hauler (")).findFirst().orElseThrow().getSize().y);
		assertTrue(line < 40f, "A single line isn't stretched, but was " + line);
		clickOnButton("Unload");

		waitUntil(() -> menuTexts().contains("Production next turn"));
		assertEquals(Optional.of(player), onRenderThread(free::owner));
		assertTrue(menuTexts().contains("Red: 1 x Hauler"));
	}

	private void clickOnButton(String text) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label button = labels().stream().filter(label -> label instanceof Button && text.equals(label.getText())).findFirst().orElseThrow();
			return button.getWorldTranslation().add(button.getSize().x / 2f, -button.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	@Test
	void should_choose_a_line_with_a_click_beside_its_text() throws Exception {
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		Planet home = homeOf(game.races().playing().getFirst(), game);
		play(game, generated);
		showPlanet(home);
		waitUntil(() -> menuTexts().contains("Production next turn"));

		String line = textStartingWith("Materials: +");
		Vector3f end = onRenderThread(() -> {
			Label label = labels().stream().filter(shown -> line.equals(shown.getText())).findFirst().orElseThrow();
			return label.getWorldTranslation().add(label.getSize().x - 5f, -label.getSize().y / 2f, 0f);
		});
		click((int) end.x, (int) end.y);
		waitUntil(() -> product(home, game).equals(new Product.RawMaterials()));
	}

	private boolean isEnabled(String button) throws Exception {
		return onRenderThread(() -> labels().stream().filter(label -> label instanceof Button && button.equals(label.getText()))
				.map(Button.class::cast).anyMatch(Button::isEnabled));
	}

	/**
	 * Zooms out until the planet is in the window, but not under the panel in the corner.
	 */
	private void clickOnPlanet(Planet planet) throws Exception {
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

	private Product product(Planet planet, GameContext game) throws Exception {
		return onRenderThread(() -> game.productions().atPlanet(planet).orElseThrow().product());
	}

	private Planet homeOf(Race race, GameContext game) {
		return game.planets().ownedBy(race).stream().max(Comparator.comparingDouble(planet -> planet.size().value())).orElseThrow();
	}

	private void play(GameContext game, GeneratedGame generated) throws Exception {
		onRenderThread(() -> {
			app.getStateManager().getState(MainMenuViewState.class).setEnabled(false);
			return app.getStateManager().attach(new GameSessionState(new PlayedGame(game, generated.player()), new Autosave(slot)));
		});
		waitForMap();
	}

	private void showPlanet(Planet planet) throws Exception {
		onRenderThread(() -> {
			app.getStateManager().getState(GameSessionState.class).showPlanet(planet.planetId());
			return true;
		});
	}

	private String textStartingWith(String start) throws Exception {
		return menuTexts().stream().filter(text -> text.startsWith(start)).findFirst().orElseThrow();
	}

	private void type(String text) throws Exception {
		for (char letter : text.toCharArray()) {
			onInput(input -> {
				input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_C, letter, true, false));
				input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_C, letter, false, false));
			});
		}
	}

	private Vector3f fieldMiddle(int number) throws Exception {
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

	private void clickOnStep(String sign, int number) throws Exception {
		Vector3f middle = onRenderThread(() -> {
			Label step = labels().stream().filter(label -> sign.equals(label.getText())).toList().get(number);
			return step.getWorldTranslation().add(step.getSize().x / 2f, -step.getSize().y / 2f, 0f);
		});
		click((int) middle.x, (int) middle.y);
	}

	private boolean isInScene(String name) throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild(name) != null);
	}

	/**
	 * A point of the window with no planet near, as every game has another map.
	 */
	private int[] emptyPlace() throws Exception {
		return onRenderThread(() -> {
			Node planets = (Node) app.getRootNode().getChild("planets");
			for (int x = 300; x < 900; x += 20) {
				Vector2f point = new Vector2f(x, 250f);
				if (planets.getChildren().stream().map(planet -> app.getCamera().getScreenCoordinates(planet.getWorldTranslation()))
						.allMatch(seen -> new Vector2f(seen.x, seen.y).distance(point) > 80f)) {
					return new int[]{x, 250};
				}
			}
			throw new IllegalStateException("Planets everywhere");
		});
	}

	private boolean isMarked() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("selection") != null);
	}

	private void startGame() throws Exception {
		waitUntil(() -> menuTexts().contains("New game"));
		clickOn("New game");
		waitUntil(() -> menuTexts().contains("Start"));
		clickOn("Start");
		waitForMap();
	}

	/**
	 * The menu bar gets its full width one frame after it appears. A click on "End turn" before that would miss.
	 */
	private void waitForMap() throws Exception {
		waitUntil(() -> !planets().isEmpty() && middleOf("End turn").x > 1100f);
	}

	private List<Spatial> planets() throws Exception {
		return onRenderThread(() -> app.getRootNode().getChild("planets") instanceof Node planets
				? List.copyOf(planets.getChildren()) : List.of());
	}

	private Vector3f groundAt(int x, int y) throws Exception {
		return onRenderThread(() -> new GroundPoint(app.getCamera(), new Vector2f(x, y)).vector());
	}

	private Vector3f cameraLocation() throws Exception {
		return onRenderThread(() -> app.getCamera().getLocation().clone());
	}

	private void assertClose(Vector3f expected, Vector3f actual) {
		assertTrue(expected.distance(actual) < 0.1f, () -> "Expected %s, but got %s".formatted(expected, actual));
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

	/**
	 * @param savedTurn of the game that can be continued
	 */
	private void waitForMenu(int savedTurn) throws Exception {
		waitUntil(() -> menuTexts().equals(List.of("Galaxy Plus", "Continue game (turn %d)".formatted(savedTurn), "New game", "Settings", "Exit")));
	}

	private void key(boolean pressed) throws Exception {
		onInput(input -> input.onKeyEvent(new KeyInputEvent(KeyInput.KEY_ESCAPE, '\0', pressed, false)));
	}

	private void clickOn(String text) throws Exception {
		Vector3f middle = middleOf(text);
		click((int) middle.x, (int) middle.y);
	}

	/**
	 * For double-clicks, which would be too slow on a busy computer.
	 */
	private void stopClock() throws Exception {
		onRenderThread(() -> {
			app.setTimer(new StandingClock());
			return true;
		});
	}

	private void click(int x, int y) throws Exception {
		move(x, y, 0);
		button(MouseInput.BUTTON_LEFT, true, x, y);
		button(MouseInput.BUTTON_LEFT, false, x, y);
	}

	private void move(int x, int y, int wheel) throws Exception {
		onInput(input -> input.onMouseMotionEvent(new MouseMotionEvent(x, y,
				x - (int) input.getCursorPosition().x, y - (int) input.getCursorPosition().y, wheel, wheel)));
	}

	private void button(int button, boolean pressed, int x, int y) throws Exception {
		onInput(input -> input.onMouseButtonEvent(new MouseButtonEvent(button, pressed, x, y)));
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
		return onRenderThread(() -> labels().stream().map(Label::getText).filter(text -> !text.isBlank()).toList());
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
