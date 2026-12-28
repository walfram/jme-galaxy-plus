package galaxy.production;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.Science;
import galaxy.Tech;
import galaxy.context.ShipGroups;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailableProductsTest {
	private final Race race = new Race("Red");
	private final Science science = new Science("mix", Map.of(Tech.ENGINES, 1.0));

	@Test
	void should_offer_what_every_race_can_make() {
		assertEquals(List.of(
				new Product.CapitalGoods(),
				new Product.RawMaterials(),
				new Product.TechLevelsOf(Tech.ENGINES),
				new Product.TechLevelsOf(Tech.WEAPONS),
				new Product.TechLevelsOf(Tech.SHIELDS),
				new Product.TechLevelsOf(Tech.CARGO)
		), new AvailableProducts(race).all());
	}

	@Test
	void should_offer_what_the_race_has_defined_sorted_by_name() {
		race.shipTypes().add(Fixtures.drone().renamed("Wasp"));
		race.shipTypes().add(Fixtures.drone().renamed("Ant"));
		race.sciences().add(science);

		List<Product> products = new AvailableProducts(race).all();

		assertEquals(List.of(
				new Product.LevelsOf(science),
				new Product.ShipsOf(Fixtures.drone().renamed("Ant")),
				new Product.ShipsOf(Fixtures.drone().renamed("Wasp"))
		), products.subList(6, products.size()));
	}

	@Test
	void planet_should_be_able_to_make_all_of_them() {
		race.shipTypes().add(Fixtures.drone());
		race.sciences().add(science);
		Planet planet = Fixtures.developedPlanet(race);
		PlanetFactory factory = new PlanetFactory(planet, new ShipGroups());

		new AvailableProducts(race).all().forEach(product -> {
			assertEquals(product, factory.productionOf(product).product());
			assertTrue(factory.productionOf(product).worksAt(planet));
			assertTrue(factory.productionOf(product).availableTo(race));
		});
	}
}
