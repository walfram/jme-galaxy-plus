package galaxy.context;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * With engine level 1, a race can send ships 40 away from its planets.
 */
class SendingRangeTest {

	private final Race race = new Race("Red");
	private final Race other = new Race("Blue");

	@Test
	void should_cover_planets_up_to_the_limit() {
		SendingRange range = rangeFrom(ownedPlanet(race, 0.0));

		assertTrue(range.covers(planetAt(40.0)));
		assertFalse(range.covers(planetAt(40.01)));
	}

	@Test
	void should_grow_with_research() {
		SendingRange range = rangeFrom(ownedPlanet(race, 0.0));

		race.research(Tech.WEAPONS, 1.0);
		assertFalse(range.covers(planetAt(60.0)));

		race.research(Tech.ENGINES, 0.5);
		assertTrue(range.covers(planetAt(60.0)));
	}

	@Test
	void should_round_the_level() {
		SendingRange range = rangeFrom(ownedPlanet(race, 0.0));

		race.research(Tech.ENGINES, 0.504);
		assertFalse(range.covers(planetAt(60.1)));

		race.research(Tech.ENGINES, 0.002);
		assertTrue(range.covers(planetAt(60.4)));
	}

	@Test
	void should_measure_from_any_own_planet_but_no_other() {
		SendingRange range = rangeFrom(
				ownedPlanet(race, 0.0), ownedPlanet(race, 200.0), ownedPlanet(other, 300.0), planetAt(400.0)
		);

		assertTrue(range.covers(planetAt(235.0)));
		assertFalse(range.covers(planetAt(305.0)));
		assertFalse(range.covers(planetAt(405.0)));
	}

	@Test
	void should_reach_across_the_edge_of_the_map() {
		SendingRange range = rangeFrom(ownedPlanet(race, 490.0));

		assertTrue(range.covers(planetAt(-490.0)));
	}

	@Test
	void should_cover_nothing_without_a_planet() {
		assertFalse(rangeFrom(planetAt(0.0)).covers(planetAt(0.0)));
	}

	private SendingRange rangeFrom(Planet... planets) {
		return new SendingRange(race, new Planets(List.of(planets)), new GalaxyMap(1000.0));
	}

	private Planet ownedPlanet(Race owner, double x) {
		Planet planet = planetAt(x);
		planet.changeOwner(owner);
		return planet;
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0));
	}
}
