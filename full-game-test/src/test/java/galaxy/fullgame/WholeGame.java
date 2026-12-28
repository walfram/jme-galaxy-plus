package galaxy.fullgame;

import galaxy.context.GameContext;
import galaxy.phase.StandardTurn;
import galaxy.players.Player;

import java.util.List;
import java.util.Random;

/**
 * A game played by automatic players. After every turn it is checked, and goes on with a saved and loaded copy.
 */
final class WholeGame {
	private final GameContext start;
	private final List<Player> players;
	private final long seed;
	private final Story story;

	WholeGame(GameContext start, List<Player> players, long seed, Story story) {
		this.start = start;
		this.players = List.copyOf(players);
		this.seed = seed;
		this.story = story;
	}

	/**
	 * Plays until the game is over, or the given number of turns has passed.
	 *
	 * @return the game after the last turn
	 * @throws AssertionError if something is wrong with the game after a turn; it names the seed and the turn
	 */
	GameContext play(int turns) {
		GameContext game = start;
		story.begin(game);
		for (int turn = 1; turn <= turns && !game.victory().isOver(); turn++) {
			try {
				game = turn(game, turn);
			} catch (RuntimeException | AssertionError problem) {
				throw new AssertionError("Seed %d, turn %d: %s".formatted(seed, turn, problem), problem);
			}
		}
		story.end(game);
		return game;
	}

	private GameContext turn(GameContext game, int turn) {
		TurnStory turnStory = story.turn(game);
		for (Player player : players) {
			player.giveOrders(game);
		}
		turnStory.ordered();

		GameContext copy = new SavedGame(game).load();
		ShipCount before = new ShipCount(game);
		new StandardTurn(new Random(seed * 1000 + turn)).execute(game);
		new StandardTurn(new Random(seed * 1000 + turn)).execute(copy);

		turnStory.played();

		new GameChecks(game).verify();
		before.requireExplained();
		new SavedGame(game).requireSameAs(new SavedGame(copy));
		return copy;
	}
}
