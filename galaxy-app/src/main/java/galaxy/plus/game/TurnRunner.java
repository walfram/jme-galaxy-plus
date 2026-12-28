package galaxy.plus.game;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.phase.StandardTurn;
import galaxy.players.Player;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Plays a turn, after the opponents have given their orders. All races count as present, also that of a person who gives
 * no orders, because silent ones would be removed from the game after a few turns.
 */
final class TurnRunner {
	private static final Logger logger = LoggerFactory.getLogger(TurnRunner.class);

	private final List<Player> opponents;
	private final StandardTurn turn;

	TurnRunner(List<Player> opponents) {
		this(opponents, new StandardTurn());
	}

	TurnRunner(List<Player> opponents, StandardTurn turn) {
		this.opponents = List.copyOf(opponents);
		this.turn = turn;
	}

	/**
	 * @throws IllegalStateException if the game is over
	 */
	void play(GameContext game) {
		game.races().playing().forEach(Race::noteSignOfLife);
		opponents.forEach(opponent -> giveOrders(opponent, game));
		turn.execute(game);
	}

	/**
	 * A refused order changes nothing in the game, so a mistake of an opponent only costs them their other orders of this turn.
	 */
	private void giveOrders(Player opponent, GameContext game) {
		try {
			opponent.giveOrders(game);
		} catch (IllegalArgumentException | IllegalStateException refusal) {
			logger.warn("An opponent gave an order that was refused in turn {}", game.turn().number(), refusal);
		}
	}
}
