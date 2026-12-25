package generator.classic;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FittedMapTest {

	@Test
	void should_leave_the_margin_beyond_the_longer_side() {
		assertEquals(new GalaxyMap(130.0), new FittedMap(List.of(planetAt(10.0, 0.0), planetAt(110.0, 40.0)), 30.0).map());
		assertEquals(new GalaxyMap(120.0), new FittedMap(List.of(planetAt(0.0, -50.0), planetAt(40.0, 50.0)), 20.0).map());
	}

	@Test
	void should_round_the_size_up() {
		assertEquals(new GalaxyMap(131.0), new FittedMap(List.of(planetAt(0.0, 0.0), planetAt(100.1, 0.0)), 30.0).map());
	}

	@Test
	void should_keep_planets_at_opposite_edges_apart() {
		FittedMap fitted = new FittedMap(List.of(planetAt(10.0, 0.0), planetAt(110.0, 0.0)), 30.0);
		List<Planet> planets = fitted.planets();

		assertEquals(30.0, fitted.map().distance(planets.get(0).coordinates(), planets.get(1).coordinates()), 1e-9);
	}

	@Test
	void should_move_planets_to_the_middle_of_the_map() {
		List<Planet> planets = new FittedMap(List.of(planetAt(10.0, 0.0), planetAt(110.0, 40.0), planetAt(20.0, 30.0)), 30.0).planets();

		assertEquals(
				List.of(new Coordinates(-50.0, -20.0), new Coordinates(50.0, 20.0), new Coordinates(-40.0, 10.0)),
				planets.stream().map(Planet::coordinates).toList()
		);
	}

	@Test
	void should_change_only_the_coordinates() {
		Planet placed = new Planet(new PlanetId("7"), new Coordinates(5.0, 6.0), new Size(900.0), new Resources(3.0),
				new PopulationOf(800.0), new IndustryOf(700.0));

		Planet moved = new FittedMap(List.of(placed), 30.0).planets().getFirst();

		assertEquals(new Coordinates(0.0, 0.0), moved.coordinates());
		assertEquals(placed.planetId(), moved.planetId());
		assertEquals(placed.size(), moved.size());
		assertEquals(placed.resources(), moved.resources());
		assertEquals(800.0, moved.population().value());
		assertEquals(700.0, moved.industry().value());
	}

	@Test
	void should_fit_a_single_planet() {
		assertEquals(new GalaxyMap(30.0), new FittedMap(List.of(planetAt(500.0, 500.0)), 30.0).map());
	}

	private Planet planetAt(double x, double y) {
		return new Planet(new Coordinates(x, y), new Size(100.0), new Resources(1.0));
	}
}
