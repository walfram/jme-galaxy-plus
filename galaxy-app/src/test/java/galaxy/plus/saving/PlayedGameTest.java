package galaxy.plus.saving;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.race.RaceId;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlayedGameTest {
	private final GameContext game = new GeneratedGame(new GameOptions(3, 5), 1).start();

	/**
	 * The colours of races follow their order.
	 */
	@Test
	void should_remember_races_that_have_left() {
		PlayedGame played = new PlayedGame(game, new RaceId("Red"));
		Race red = game.races().raceById("Red");
		for (Planet planet : game.planets().ownedBy(red)) {
			planet.clear();
			game.productions().abandon(planet);
		}
		game.races().remove(red);

		ObjectNode saved = new ObjectMapper().createObjectNode();
		played.serializeTo(saved);
		PlayedGame read = new PlayedGame(saved);

		assertEquals(new RaceId("Red"), read.player());
		assertEquals(List.of(new RaceId("Red"), new RaceId("Green"), new RaceId("Blue")), read.races());
		assertEquals(2, read.game().races().playing().size());
	}

	@Test
	void should_refuse_a_player_who_never_was_in_the_game() {
		assertThrows(IllegalArgumentException.class, () -> new PlayedGame(game, new RaceId("Pink")));
	}
}
