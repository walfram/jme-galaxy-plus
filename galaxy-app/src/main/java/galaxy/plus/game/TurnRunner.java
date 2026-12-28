package galaxy.plus.game;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.phase.StandardTurn;

/**
 * Plays a turn. Nobody controls the other races yet, so they give no orders. All races count as present, because
 * silent ones would be removed from the game after a few turns.
 */
final class TurnRunner {
	private final StandardTurn turn;

	TurnRunner() {
		this(new StandardTurn());
	}

	TurnRunner(StandardTurn turn) {
		this.turn = turn;
	}

	/**
	 * @throws IllegalStateException if the game is over
	 */
	void play(GameContext game) {
		game.races().playing().forEach(Race::noteSignOfLife);
		turn.execute(game);
	}
}
