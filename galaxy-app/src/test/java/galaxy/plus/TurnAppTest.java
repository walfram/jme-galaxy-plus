package galaxy.plus;

import com.jme3.math.Vector3f;
import com.simsilica.lemur.Button;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Victory;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.PlayedGame;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import galaxy.ship.Weapons;
import galaxy.victory.NoVictory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ending turns, what is told about them, and taking orders back.
 */
class TurnAppTest extends AppTest {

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
		enter(new PlayedGame(over, generated.player()));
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
		Vector3f start = cameraLocation();
		move(640, 400, 1);
		waitUntil(() -> !start.equals(cameraLocation()));
		Vector3f closer = cameraLocation();
		typeName(0, "Earth");
		clickOnButton("Rename");
		waitUntil(() -> menuTexts().containsAll(List.of("Planet Earth", "Undo renaming planet Earth")));
		assertEquals(closer, cameraLocation(), "An order doesn't move the camera");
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
}
