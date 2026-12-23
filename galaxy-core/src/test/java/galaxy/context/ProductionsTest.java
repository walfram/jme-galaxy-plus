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
import galaxy.production.ShipGroupUpgradeProduction;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class ProductionsTest {

	private final Race race = new Race("test");
	private final Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));

	@Test
	void should_replace_science_research() {
		Science science = new Science("engines-only", Map.of(Tech.ENGINES, 1.0));

		shouldReplace(new ResearchScienceProduction(science));
	}

	@Test
	void should_replace_ship_group_upgrade() {
		ShipGroup drones = new ShipGroup(race, Fixtures.drone());

		shouldReplace(new ShipGroupUpgradeProduction(drones));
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
