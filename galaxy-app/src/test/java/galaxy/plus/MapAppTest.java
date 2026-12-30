package galaxy.plus;

import com.jme3.input.MouseInput;
import com.jme3.input.event.MouseButtonEvent;
import com.jme3.math.Vector2f;
import com.jme3.math.Vector3f;
import com.jme3.scene.Node;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.scene.GroundPoint;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The map: moving over it, choosing planets, and what is drawn on it.
 */
class MapAppTest extends AppTest {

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
}
