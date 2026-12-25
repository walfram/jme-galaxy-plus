package generator.app;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import generator.GeneratedPlanets;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlanetKindsTest {

	@ParameterizedTest
	@CsvSource({
			"2000.0, SUPER_GIANT",
			"1999.9, GIANT",
			"500.0, NORMAL",
			"10.0, SMALL",
			"9.99, ASTEROID"
	})
	void should_class_free_planets_by_size(double size, PlanetKind expected) {
		Planet planet = new Planet(new Coordinates(0, 0), new Size(size), new Resources(1.0));

		assertEquals(Map.of(planet, expected), new PlanetKinds(new FreePlanets(List.of(planet))).byPlanet());
	}

	private record FreePlanets(List<Planet> allPlanets) implements GeneratedPlanets {
		@Override
		public GalaxyMap map() {
			return new GalaxyMap(1000.0);
		}

		@Override
		public List<List<Planet>> homeworlds() {
			return List.of();
		}
	}
}
