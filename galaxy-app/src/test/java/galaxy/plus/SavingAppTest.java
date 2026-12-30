package galaxy.plus;

import com.jme3.math.Vector3f;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Saving a game and continuing it.
 */
class SavingAppTest extends AppTest {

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
		waitForMenu();
		GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
		GameContext game = generated.start();
		play(game, generated);
		onRenderThread(() -> {
			game.give(new DefineShipType(game.races().playing().getFirst(), HAULER));
			return true;
		});
		stop();
		assertTrue(slot.read().orElseThrow().game().races().playing().getFirst().shipTypes().all().contains(HAULER));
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
}
