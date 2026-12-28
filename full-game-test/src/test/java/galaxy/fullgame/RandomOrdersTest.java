package galaxy.fullgame;

import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.players.Player;
import galaxy.players.SimplePlayer;
import galaxy.victory.NoVictory;
import generator.NewGame;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Three players give random orders.
 */
class RandomOrdersTest {
	private static final int KINDS_OF_ORDERS = 32;
	private static final int GAMES = 20;
	private static final int TURNS = 40;

	@Test
	void game_should_stay_sound_whatever_is_ordered() {
		Map<String, Integer> accepted = new TreeMap<>();

		int left = 0;

		for (long seed = 1; seed <= GAMES; seed++) {
			GameContext start = new NewGame(List.of("Red", "Green", "Blue"), new ClassicGeneratedPlanets(3, 10, seed), new NoVictory()).start();
			GameContext end = new WholeGame(start, List.of(
					progress("Red"),
					progress("Green"),
					progress("Blue"),
					new RandomPlayer("Red", seed, accepted),
					new RandomPlayer("Green", seed + 1000, accepted),
					new RandomPlayer("Blue", seed + 2000, accepted)
			), seed, new ShortStory(System.out, "Random orders, seed " + seed)).play(TURNS);
			left += 3 - end.races().size();
		}

		assertEquals(KINDS_OF_ORDERS, accepted.size(), () -> "Only these were ever accepted: " + accepted);
		assertTrue(left > 0, "Some races leave the game");
	}

	/**
	 * Random orders hardly raise any tech level, and without that nothing can be upgraded.
	 */
	private Player progress(String raceId) {
		return new SimplePlayer(raceId, List.of((game, race) -> List.of(Tech.values()).forEach(tech -> race.research(tech, 0.05))));
	}
}
