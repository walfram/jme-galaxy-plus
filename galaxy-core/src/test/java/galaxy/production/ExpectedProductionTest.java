package galaxy.production;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.cargo.Materials;
import galaxy.context.ShipGroups;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What a production says it would make must be what it then makes.
 */
class ExpectedProductionTest {
	private final Race race = new Race("Red");
	private final Planet planet = Fixtures.developedPlanet(race);

	@Test
	void capital_should_come_as_expected() {
		// without materials, with some, and with more than can be used
		for (double materials : new double[]{0.0, 50.0, 10_000.0}) {
			planet.unloadMaterials(new Materials(materials));
			double before = planet.capital().quantity();
			double stock = planet.materials().quantity();
			CapitalProduction production = new CapitalProduction(planet);

			double expected = production.expected();
			assertEquals(stock, planet.materials().quantity(), "Asking changes nothing");

			production.produce();
			assertEquals(before + expected, planet.capital().quantity(), 1e-9);
		}
	}

	@Test
	void materials_should_come_as_expected() {
		MaterialsProduction production = new MaterialsProduction(planet);

		assertEquals(10_000.0, production.expected());
		production.produce();
		assertEquals(10_000.0, planet.materials().quantity());
	}

	@Test
	void research_should_come_as_expected() {
		ResearchTechProduction engines = new ResearchTechProduction(planet, Tech.ENGINES);

		assertEquals(0.2, engines.expected());
		assertEquals(0.2, new ResearchScienceProduction(planet, new Science("mix", Map.of(Tech.CARGO, 1.0))).expected());
		engines.produce();
		assertEquals(1.2, race.techLevels().engines().value(), 1e-9);
	}

	@Test
	void ships_should_come_as_expected() {
		ShipGroups shipGroups = new ShipGroups();
		ShipGroupBuildProduction production = new ShipGroupBuildProduction(planet, Fixtures.cruiser(), shipGroups);

		int ships = (int) (production.expected() / Fixtures.cruiser().mass());
		production.produce();

		assertEquals(ships, shipGroups.all().stream().mapToInt(state -> state.group().groupSize()).sum());
	}
}
