package galaxy.fullgame;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.players.Habit;

/**
 * Does something in one turn only.
 */
final class OnTurn implements Habit {
	private final int turn;
	private final Habit habit;

	/**
	 * @param turn the turn number the game shows when the orders are given; 0 is before the first turn
	 */
	OnTurn(int turn, Habit habit) {
		this.turn = turn;
		this.habit = habit;
	}

	@Override
	public void act(GameContext game, Race race) {
		if (game.turn().number() == turn) {
			habit.act(game, race);
		}
	}
}
