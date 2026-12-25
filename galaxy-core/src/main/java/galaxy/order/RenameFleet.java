package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Gives a fleet another name that the race doesn't use yet.
 */
public final class RenameFleet implements Order {
	private final Race race;
	private final String name;
	private final String newName;

	public RenameFleet(Race race, String name, String newName) {
		this.race = race;
		this.name = name;
		this.newName = newName;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (context.shipGroups().hasFleet(race, newName)) {
			throw new IllegalStateException("Race %s already has a fleet %s".formatted(race.raceId().value(), newName));
		}

		context.shipGroups().fleet(race, name).forEach(group -> context.shipGroups().joinFleet(group, newName));
	}
}
