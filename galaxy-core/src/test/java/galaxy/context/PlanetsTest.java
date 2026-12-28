package galaxy.context;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.planet.PlanetId;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlanetsTest {

	@Test
	void should_not_change_with_the_map_it_was_made_from() {
		Planet planet = Fixtures.emptyPlanet();
		Map<PlanetId, Planet> source = new HashMap<>(Map.of(planet.planetId(), planet));
		Planets planets = new Planets(source);

		source.clear();

		assertEquals(1, planets.size());
	}

	@Test
	void should_list_free_and_owned_planets() {
		Planet free = Fixtures.emptyPlanet();
		Planet owned = Fixtures.developedPlanet(new Race("test"));

		assertEquals(List.of(free, owned), new Planets(List.of(free, owned)).all());
	}
}
