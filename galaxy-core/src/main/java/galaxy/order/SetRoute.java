package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Cargo;
import galaxy.context.GameContext;
import galaxy.context.Route;

/**
 * From now on, ships at the planet take all it can spare of one kind of cargo to the destination, or go there
 * empty. The destination may be out of range: the route then waits until the race can reach it. Port of
 * OpenGS's {@code SetRoute}.
 */
public final class SetRoute implements Order {
	private final Race race;
	private final Planet source;
	private final Cargo cargo;
	private final Planet destination;

	/**
	 * @param cargo what to send, or {@link galaxy.cargo.EmptyCargo} for empty ships; its quantity doesn't matter
	 */
	public SetRoute(Race race, Planet source, Cargo cargo, Planet destination) {
		this.race = race;
		this.source = source;
		this.cargo = cargo;
		this.destination = destination;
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
		context.routes().set(new Route(source, cargo, destination));
	}
}
