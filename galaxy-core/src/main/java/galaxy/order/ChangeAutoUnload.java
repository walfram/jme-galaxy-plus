package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Turns automatic unloading at the race's own planets on or off.
 */
public final class ChangeAutoUnload implements Order {
	private final Race race;
	private final boolean on;

	public ChangeAutoUnload(Race race, boolean on) {
		this.race = race;
		this.on = on;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		race.changeAutoUnload(on);
	}
}
