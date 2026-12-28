package galaxy.production;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Science;
import galaxy.Tech;
import galaxy.context.ShipGroups;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductTest {

	private final Planet planet = Fixtures.emptyPlanet();

	@Test
	void every_production_should_say_what_it_makes() {
		Science science = new Science("mix", Map.of(Tech.ENGINES, 1.0));

		assertEquals(new Product.CapitalGoods(), new CapitalProduction(planet).product());
		assertEquals(new Product.RawMaterials(), new MaterialsProduction(planet).product());
		assertEquals(new Product.TechLevelsOf(Tech.SHIELDS), new ResearchTechProduction(planet, Tech.SHIELDS).product());
		assertEquals(new Product.LevelsOf(science), new ResearchScienceProduction(planet, science).product());
		assertEquals(new Product.ShipsOf(Fixtures.drone()), new ShipGroupBuildProduction(planet, Fixtures.drone(), new ShipGroups()).product());
	}
}
