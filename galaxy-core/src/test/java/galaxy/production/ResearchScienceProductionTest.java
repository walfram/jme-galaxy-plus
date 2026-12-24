package galaxy.production;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The planet's effort is 1000, which is worth 0.2 levels of a single tech.
 */
class ResearchScienceProductionTest {

	private final Race race = new Race("test");
	private final Planet planet = Fixtures.developedPlanet(race);

	@Test
	void should_split_effort_by_ratio() {
		research(Map.of(Tech.ENGINES, 0.75, Tech.SHIELDS, 0.25));

		assertLevels(1.15, 1.0, 1.05, 1.0);
	}

	@Test
	void should_use_only_the_proportions_of_the_ratios() {
		research(Map.of(Tech.WEAPONS, 3.0, Tech.CARGO, 1.0));

		assertLevels(1.0, 1.15, 1.0, 1.05);
	}

	@Test
	void should_match_tech_research_when_science_has_one_tech() {
		research(Map.of(Tech.ENGINES, 5.0));

		assertLevels(1.2, 1.0, 1.0, 1.0);
	}

	private void research(Map<Tech, Double> ratios) {
		new ResearchScienceProduction(planet, new Science("mix", ratios)).produce();
	}

	private void assertLevels(double engines, double weapons, double shields, double cargo) {
		assertEquals(engines, race.techLevels().engines().value(), 1e-9);
		assertEquals(weapons, race.techLevels().weapons().value(), 1e-9);
		assertEquals(shields, race.techLevels().shields().value(), 1e-9);
		assertEquals(cargo, race.techLevels().cargo().value(), 1e-9);
	}

}
