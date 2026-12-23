package generator.classic;

import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import generator.GeneratedPlanets;
import org.junit.jupiter.api.Test;
import random.Distribution;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

public class ClassicGalaxyGeneratorTest {

	private static final int SEEDS = 100;
	private static final double EPSILON = 1e-9;

	private final int raceCount = 10;
	private final int planetRatio = 10;
	private final long seed = 127;

	private final GeneratedPlanets generatedPlanets = new ClassicGeneratedPlanets(raceCount, planetRatio, seed);

	@Test
	void should_generate_correct_number_of_home_worlds() {
		List<List<Planet>> homeWorlds = generatedPlanets.homeworlds();
		assertEquals(raceCount, homeWorlds.size());

		for (List<Planet> homeWorld : homeWorlds) {
			assertEquals(3, homeWorld.size());
		}
	}

	@Test
	void should_generate_correct_number_of_planets() {
		List<Planet> planets = generatedPlanets.allPlanets();
		assertEquals(raceCount * planetRatio, planets.size());
	}

	@Test
	void should_return_same_planets_on_every_call() {
		List<Planet> planets = generatedPlanets.allPlanets();

		assertSame(planets, generatedPlanets.allPlanets());
		for (List<Planet> home : generatedPlanets.homeworlds()) {
			assertTrue(planets.containsAll(home));
		}
	}

	@Test
	void should_return_read_only_lists() {
		assertThrows(UnsupportedOperationException.class, () -> generatedPlanets.allPlanets().clear());
		assertThrows(UnsupportedOperationException.class, () -> generatedPlanets.homeworlds().clear());
		assertThrows(UnsupportedOperationException.class, () -> generatedPlanets.homeworlds().getFirst().clear());
	}

	@Test
	void should_generate_same_map_for_same_seed() {
		assertEquals(coordinates(generatedPlanets), coordinates(new ClassicGeneratedPlanets(raceCount, planetRatio, seed)));
		assertNotEquals(coordinates(generatedPlanets), coordinates(new ClassicGeneratedPlanets(raceCount, planetRatio, seed + 1)));
	}

	@Test
	void should_give_planets_same_ids_for_same_seed() {
		assertEquals(ids(generatedPlanets), ids(new ClassicGeneratedPlanets(raceCount, planetRatio, seed)));
		assertNotEquals(ids(generatedPlanets), ids(new ClassicGeneratedPlanets(raceCount, planetRatio, seed + 1)));
	}

	@Test
	void should_number_planets_from_one_in_random_order() {
		List<PlanetId> inOrder = IntStream.rangeClosed(1, raceCount * planetRatio)
				.mapToObj(number -> new PlanetId(String.valueOf(number)))
				.toList();
		List<PlanetId> ids = ids(generatedPlanets);

		assertNotEquals(inOrder, ids);
		assertEquals(inOrder.size(), ids.size());
		assertTrue(ids.containsAll(inOrder));
	}

	@Test
	void should_generate_only_home_planets_for_smallest_ratio() {
		GeneratedPlanets smallest = new ClassicGeneratedPlanets(1, 3, seed);

		assertEquals(3, smallest.allPlanets().size());
		assertEquals(List.of(smallest.allPlanets()), smallest.homeworlds());
	}

	@Test
	void should_reject_too_few_planets_per_race() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> new ClassicGeneratedPlanets(raceCount, 2, seed));
		assertTrue(e.getMessage().contains("planetRatio"));
	}

	@Test
	void should_reject_map_without_races() {
		IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
				() -> new ClassicGeneratedPlanets(0, planetRatio, seed));
		assertTrue(e.getMessage().contains("raceCount"));
	}

	@Test
	void should_take_free_planets_from_the_given_distribution() {
		PlanetType dwarf = new PlanetType(42.0, 43.0, 1.0, 2.0, 1.0, 5.0);
		List<Planet> planets = new ClassicGeneratedPlanets(raceCount, planetRatio, seed, new Distribution<>(List.of(dwarf))).allPlanets();

		assertTrue(planets.stream().skip(raceCount * 3).allMatch(planet -> planet.size().value() >= 42.0 && planet.size().value() <= 43.0));
	}

	@Test
	void should_keep_homeworlds_apart() {
		for (long s = 0; s < SEEDS; s++) {
			List<List<Planet>> homes = new ClassicGeneratedPlanets(raceCount, planetRatio, s).homeworlds();

			for (int i = 0; i < homes.size(); i++) {
				for (int j = i + 1; j < homes.size(); j++) {
					assertAtLeast(30.0, homes.get(i).getFirst(), homes.get(j).getFirst(), s);
				}
			}
		}
	}

	@Test
	void should_place_daughter_worlds_near_their_homeworld() {
		for (long s = 0; s < SEEDS; s++) {
			for (List<Planet> home : new ClassicGeneratedPlanets(raceCount, planetRatio, s).homeworlds()) {
				for (Planet daughter : home.subList(1, home.size())) {
					assertAtLeast(5.0, home.getFirst(), daughter, s);
					assertTrue(distance(home.getFirst(), daughter) <= 10.0 + EPSILON, "seed " + s);
				}
			}
		}
	}

	@Test
	void should_keep_minimum_distance_between_planets() {
		for (long s = 0; s < SEEDS; s++) {
			List<Planet> planets = new ClassicGeneratedPlanets(raceCount, planetRatio, s).allPlanets();
			int homePlanets = raceCount * 3;

			for (int i = 0; i < planets.size(); i++) {
				// planets are listed in the order they were placed, and each one keeps
				// its own distance from everything placed before it
				double minDistance = i < homePlanets ? 5.0 : minDistance(planets.get(i));
				for (int j = 0; j < i; j++) {
					assertAtLeast(minDistance, planets.get(i), planets.get(j), s);
				}
			}
		}
	}

	private static double minDistance(Planet planet) {
		double size = planet.size().value();
		return new ClassicPlanetDistribution().items().stream()
				.filter(type -> type.minSize() <= size && size < type.maxSize())
				.findFirst()
				.orElseThrow()
				.minDistance();
	}

	private static void assertAtLeast(double expected, Planet a, Planet b, long seed) {
		double distance = distance(a, b);
		assertTrue(distance >= expected - EPSILON, "seed %d: distance %s is below %s".formatted(seed, distance, expected));
	}

	private static double distance(Planet a, Planet b) {
		return Math.hypot(a.coordinates().x() - b.coordinates().x(), a.coordinates().y() - b.coordinates().y());
	}

	private static List<PlanetId> ids(GeneratedPlanets generated) {
		return generated.allPlanets().stream().map(Planet::planetId).toList();
	}

	private static List<Coordinates> coordinates(GeneratedPlanets generated) {
		return generated.allPlanets().stream().map(Planet::coordinates).toList();
	}

}
