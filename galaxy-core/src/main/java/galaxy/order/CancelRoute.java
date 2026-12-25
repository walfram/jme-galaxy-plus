package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.context.GameContext;

/**
 * The planet stops sending this kind of cargo by itself. Ships on their way go on.
 */
public final class CancelRoute implements Order {
	private final Race race;
	private final Planet source;
	private final Cargo cargo;

	public CancelRoute(Race race, Planet source, Cargo cargo) {
		this.race = race;
		this.source = source;
		this.cargo = cargo;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (source.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s does not belong to race %s".formatted(source.planetId().value(), race.raceId().value()));
		}
		context.routes().cancel(source, cargo);
	}
}
