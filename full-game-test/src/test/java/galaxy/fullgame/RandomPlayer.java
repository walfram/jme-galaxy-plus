package galaxy.fullgame;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.QuitGame;
import galaxy.players.Player;
import galaxy.race.RaceId;

import java.util.Map;
import java.util.Random;

/**
 * Gives random orders, and checks that a refused order changes nothing. Any order takes back a request to quit,
 * so once in a while the player gives none after such a request, and the race leaves the game.
 */
final class RandomPlayer implements Player {
	private static final int ORDERS = 20;
	private static final int REQUESTS_PER_LEAVING = 20;

	private final RaceId raceId;
	private final Random random;
	private final Map<String, Integer> accepted;
	private boolean leaving = false;

	/**
	 * @param accepted counts the orders that were carried out, by their kind
	 */
	RandomPlayer(String raceId, long seed, Map<String, Integer> accepted) {
		this.raceId = new RaceId(raceId);
		this.random = new Random(seed);
		this.accepted = accepted;
	}

	@Override
	public void giveOrders(GameContext game) {
		if (leaving) {
			return;
		}
		game.races().playing().stream()
				.filter(race -> race.raceId().equals(raceId))
				.forEach(race -> giveOrders(game, race));
	}

	private void giveOrders(GameContext game, Race race) {
		// even a refused order shows that the player is there
		race.noteOrder();

		for (int i = 0; i < ORDERS && !leaving; i++) {
			Order order = new RandomOrders(game, race, random).next();
			SavedGame before = new SavedGame(game);
			String kind = order.getClass().getSimpleName();
			// an order may cancel an earlier request to quit, even if it is refused
			boolean quitting = race.quitCountdown().quitting();
			try {
				game.give(order);
				accepted.merge(kind, 1, Integer::sum);
				leaving = order instanceof QuitGame && random.nextInt(REQUESTS_PER_LEAVING) == 0;
			} catch (IllegalStateException | IllegalArgumentException refusal) {
				if (!quitting) {
					before.requireUnchanged(game, "%s was refused (%s), but changed the game".formatted(kind, refusal.getMessage()));
				}
			}
		}
	}
}
