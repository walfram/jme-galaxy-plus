package generator.app;

import generator.GeneratedPlanets;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class MapStatisticsTest {

	private final GeneratedPlanets map = new ClassicGeneratedPlanets(10, 10, 1337);
	private final MapStatistics statistics = new MapStatistics(1337, map);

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
		int size = (int) map.map().size();
		assertEquals("Map size: " + size + " x " + size, lines.get(3));
		assertEquals(4 + PlanetKind.values().length, lines.size());
		assertTrue(lines.get(4).contains("homeworld") && lines.get(4).endsWith("10"));
	}
}
