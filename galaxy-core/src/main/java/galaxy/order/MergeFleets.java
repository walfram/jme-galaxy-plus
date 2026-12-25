package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Moves all groups of a fleet to another one at the same place, which ends the first.
 */
public final class MergeFleets implements Order {
	private final Race race;
	private final String name;
	private final String into;

	public MergeFleets(Race race, String name, String into) {
		this.race = race;
		this.name = name;
		this.into = into;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (name.equals(into)) {
			throw new IllegalArgumentException("Cannot merge fleet %s with itself".formatted(name));
		}
		if (!context.shipGroups().hasFleet(race, into)) {
			throw new IllegalArgumentException("Race %s has no fleet %s".formatted(race.raceId().value(), into));
		}

		context.shipGroups().fleet(race, name).forEach(group -> context.shipGroups().joinFleet(group, into));
	}
}
