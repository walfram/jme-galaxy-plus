package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.Science;
import galaxy.context.GameContext;

/**
 * Removes a science that no planet is researching, so its name can be used again.
 */
public final class RemoveScience implements Order {
	private final Race race;
	private final Science science;

	public RemoveScience(Race race, Science science) {
		this.race = race;
		this.science = science;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (context.productions().isResearching(race, science)) {
			throw new IllegalStateException("Cannot remove science %s, race %s is still researching it".formatted(science.name(), race.raceId().value()));
		}

		race.sciences().remove(science);
	}
}
