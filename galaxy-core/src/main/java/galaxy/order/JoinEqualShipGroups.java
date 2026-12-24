package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Joins all equal ship groups of the race, wherever they are. OpenGS's {@code JoinGroups} without a group.
 */
public final class JoinEqualShipGroups implements Order {
	private final Race race;

	public JoinEqualShipGroups(Race race) {
		this.race = race;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		context.shipGroups().joinEqual(race);
	}
}
