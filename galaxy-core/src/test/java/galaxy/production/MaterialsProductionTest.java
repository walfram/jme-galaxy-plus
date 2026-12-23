package galaxy.production;

import galaxy.Planet;
import galaxy.Production;
import galaxy.planet.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaterialsProductionTest {

	@Test
	void test_produce_materials() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);

		assertEquals(0.0, planet.materials().quantity());

		Production production = new MaterialsProduction(planet);
		production.produce();

		assertEquals(10000.0, planet.materials().quantity());
	}

}
