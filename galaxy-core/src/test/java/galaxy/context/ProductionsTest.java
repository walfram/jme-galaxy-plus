package galaxy.context;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.production.CapitalProduction;
import galaxy.production.ResearchScienceProduction;
import galaxy.production.ShipGroupBuildProduction;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionsTest {

	private final Race race = new Race("test");
	private final Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

	@Test
	void should_replace_science_research() {
		Science science = new Science("engines-only", Map.of(Tech.ENGINES, 1.0));
		race.sciences().add(science);

		shouldReplace(new ResearchScienceProduction(planet, science));
	}

	@Test
	void should_return_materials_of_an_unfinished_ship_only_once() {
		race.shipTypes().add(Fixtures.battleCruiser());
		Planet shipyard = Fixtures.developedPlanet(race);
		Production ships = new ShipGroupBuildProduction(shipyard, Fixtures.battleCruiser(), new ShipGroups());
		Production capital = new CapitalProduction(shipyard);
		Productions productions = new Productions();
		productions.start(shipyard, race, ships);
		productions.produce();

		productions.start(shipyard, race, capital);
		double returned = shipyard.materials().quantity();
		assertTrue(returned > 0.0);

		productions.start(shipyard, race, ships);
		productions.start(shipyard, race, ships);
		productions.start(shipyard, race, capital);
		assertEquals(returned, shipyard.materials().quantity());
	}

	@Test
	void abandoned_production_should_return_no_materials() {
		race.shipTypes().add(Fixtures.battleCruiser());
		Planet shipyard = Fixtures.developedPlanet(race);
		Productions productions = new Productions();
		productions.start(shipyard, race, new ShipGroupBuildProduction(shipyard, Fixtures.battleCruiser(), new ShipGroups()));
		productions.produce();

		productions.abandon(shipyard);

		assertTrue(productions.atPlanet(shipyard).isEmpty());
		assertEquals(0.0, shipyard.materials().quantity());
	}

	private void shouldReplace(Production previous) {
		Productions productions = new Productions();
		productions.start(planet, race, previous);

		Production next = new CapitalProduction(planet);
		productions.start(planet, race, next);

		assertSame(next, productions.atPlanet(planet).orElseThrow());
		assertEquals(0.0, planet.materials().quantity());
	}

}
