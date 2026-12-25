package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * The player wants to leave. The race still plays three full turns, and stays if its player gives any other
 * order in that time.
 */
public final class QuitGame implements Order {
	private final Race race;

	public QuitGame(Race race) {
		this.race = race;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		race.askToQuit();
	}
}
