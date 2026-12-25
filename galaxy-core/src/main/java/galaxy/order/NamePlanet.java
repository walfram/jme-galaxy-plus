package galaxy.order;

import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Gives a planet of the race a name that no other planet has. It keeps the name when its owner changes.
 */
public final class NamePlanet implements Order {
	private final Race race;
	private final Planet planet;
	private final String name;

	public NamePlanet(Race race, Planet planet, String name) {
		this.race = race;
		this.planet = planet;
		this.name = name;
	}

	@Override
	public Race race() {
		return race;
	}

	@Override
	public void applyTo(GameContext context) {
		if (planet.owner().filter(race::equals).isEmpty()) {
			throw new IllegalStateException("Planet %s does not belong to race %s".formatted(planet.planetId().value(), race.raceId().value()));
		}
		context.planets().rename(planet, name);
	}
}
