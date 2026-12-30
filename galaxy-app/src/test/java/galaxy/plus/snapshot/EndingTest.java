package galaxy.plus.snapshot;

import galaxy.context.GameContext;
import galaxy.context.Victory;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.race.RaceId;
import galaxy.victory.NoVictory;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EndingTest {
	private final GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
	private final GameContext game = generated.start();

	@Test
	void should_be_missing_while_the_player_plays() {
		assertEquals(Optional.empty(), new GalaxySnapshot(game, generated.player()).ending());
	}

	@Test
	void should_name_all_winners() {
		Ending ending = wonBy("Red", "Green");

		assertEquals("You have won", ending.title());
		// each of the three races has as many people as the others
		assertTrue(ending.text().startsWith("Red and Green won in turn 0, with 66.7% of all votes."), ending.text());
	}

	@Test
	void should_tell_who_has_won_instead_of_the_player() {
		assertEquals("You have lost", wonBy("Blue").title());
		assertTrue(wonBy("Blue").text().startsWith("Blue won in turn 0, with 33.3%"));
		assertEquals("No race is left in turn 0, so nobody has won.", wonBy().text());
	}

	@Test
	void should_let_the_player_watch_the_others() {
		game.races().remove(game.races().raceById("Red"));

		Ending ending = new GalaxySnapshot(game, generated.player()).ending().orElseThrow();

		assertEquals("You are out of the game", ending.title());
		assertEquals("Keep watching", ending.stay());
	}

	private Ending wonBy(String... winners) {
		Victory victory = new Victory(new NoVictory(), true, Stream.of(winners).map(RaceId::new).toList());
		GameContext over = new GameContext(game.map(), game.races(), game.planets(), game.shipGroups(), game.productions(), game.turn(), victory);
		return new GalaxySnapshot(over, generated.player()).ending().orElseThrow();
	}
}
