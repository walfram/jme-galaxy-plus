package galaxy.order;

import galaxy.Order;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Gives all votes of a race to another one, or back to itself. They stay there until the next such order, or
 * until the other race leaves the game.
 */
public final class VoteFor implements Order {
	private final Race race;
	private final Race other;

	public VoteFor(Race race, Race other) {
		this.race = race;
		this.other = other;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (!context.races().playing().contains(other)) {
			throw new IllegalStateException("Race %s isn't in the game, nobody can vote for it".formatted(other.raceId().value()));
		}
		race.voteFor(other);
	}
}
