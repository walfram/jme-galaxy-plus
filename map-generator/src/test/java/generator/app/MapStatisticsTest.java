package generator.app;

import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class MapStatisticsTest {

	private final MapStatistics statistics = new MapStatistics(1337, new ClassicGeneratedPlanets(10, 10, 1337));

	@Test
	void should_count_homeworlds_and_daughters_per_race() {
		Map<PlanetKind, Integer> counts = statistics.counts();

		assertEquals(10, counts.get(PlanetKind.HOMEWORLD));
		assertEquals(20, counts.get(PlanetKind.DAUGHTER));
	}

	@Test
	void should_count_every_planet_once() {
		int sum = statistics.counts().values().stream().mapToInt(Integer::intValue).sum();

		assertEquals(100, sum);
	}

	@Test
	void should_print_totals_then_one_line_per_kind() {
		List<String> lines = statistics.lines();

		assertEquals("Seed: 1337", lines.get(0));
		assertEquals("Races: 10", lines.get(1));
		assertEquals("Planets: 100", lines.get(2));
		assertEquals(3 + PlanetKind.values().length, lines.size());
		assertTrue(lines.get(3).contains("homeworld") && lines.get(3).endsWith("10"));
	}

	@Test
	void should_class_free_planets_by_size() {
		assertEquals(PlanetKind.SUPER_GIANT, PlanetKind.bySize(2000.0));
		assertEquals(PlanetKind.GIANT, PlanetKind.bySize(1999.9));
		assertEquals(PlanetKind.NORMAL, PlanetKind.bySize(500.0));
		assertEquals(PlanetKind.SMALL, PlanetKind.bySize(10.0));
		assertEquals(PlanetKind.ASTEROID, PlanetKind.bySize(9.99));
	}
}
