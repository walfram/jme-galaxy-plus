package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Ends a fleet. Its groups go on the same way, but each at its own speed.
 */
public final class DisbandFleet implements Order {
	private final Race race;
	private final String name;

	public DisbandFleet(Race race, String name) {
		this.race = race;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		context.shipGroups().fleet(race, name).forEach(context.shipGroups()::leaveFleet);
	}
}
