package galaxy.victory;

import galaxy.GalaxyConstants;
import galaxy.Race;
import galaxy.context.Planets;
import galaxy.context.Races;

import java.util.Collection;

/**
 * How many votes each race has: one per 1,000 population on its planets. Colonists don't count.
 */
public final class Votes {
	private final Races races;
	private final Planets planets;

	public Votes(Races races, Planets planets) {
		this.races = races;
		this.planets = planets;
	}

	public double of(Race race) {
		return planets.ownedBy(race).stream().mapToDouble(planet -> planet.population().value()).sum() / GalaxyConstants.POPULATION_PER_VOTE;
	}

	public double of(Collection<Race> group) {
		return group.stream().mapToDouble(this::of).sum();
	}

	public double total() {
		return of(races.playing());
	}
}
