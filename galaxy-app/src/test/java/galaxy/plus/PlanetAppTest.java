package galaxy.plus;

import com.jme3.input.MouseInput;
import com.jme3.math.Vector3f;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Production;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.PlayedGame;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A planet close up, and the orders for it.
 */
class PlanetAppTest extends AppTest {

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

	/**
	 * The panel opens at the first click, and must not be in the way of the second one.
	 */
	@Test
	void should_notice_a_double_click_where_the_panel_opens() throws Exception {
		waitForMenu();
		// always the same map, because near the edge of a map the camera would stop before the planet is in the corner
		GeneratedGame generated = new GeneratedGame(new GameOptions(5, 10), 1);
		enter(new PlayedGame(generated.start(), generated.player()));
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

	/**
	 * For double-clicks, which would be too slow on a busy computer.
	 */
	private void stopClock() throws Exception {
		onRenderThread(() -> {
			app.setTimer(new StandingClock());
			return true;
		});
	}
}
