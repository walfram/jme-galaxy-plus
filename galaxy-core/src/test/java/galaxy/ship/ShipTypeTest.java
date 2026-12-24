package galaxy.ship;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipTypeTest {

	@Test
	void test_ship_type_only_engines() {
		ShipType type = new ShipType("drone", new Engines(1.0));

		assertEquals(20.0, type.speed());
		assertEquals(1.0, type.mass());
	}

	@Test
	void test_ship_engines_and_shields() {
		ShipType flak = new ShipType("flak", new Engines(1.0), new Shields(2.0));
		assertEquals(3.0, flak.mass());
		assertEquals(6.666666666666667, flak.speed());

		ShipType fastFlak = new ShipType("fast-flak", new Engines(1.01), new Shields(1.01));
		assertEquals(2.02, fastFlak.mass());
		assertEquals(10.0, fastFlak.speed());

		ShipType drone = new ShipType("drone", new Engines(1.0), new Shields(1.0));
		assertEquals(2.0, drone.mass());
		assertEquals(10.0, drone.speed());
	}

	@Test
	void test_all_components() {
		ShipType type = new ShipType("drone-mk-2", new Engines(1.0), new Weapons(1, 1.0), new Shields(1.0), new CargoBay(1.0));
		assertEquals(5.0, type.speed());
		assertEquals(4.0, type.mass());
	}

	@Test
	void should_cost_only_the_components_that_improve() {
		ShipType type = new ShipType("gunship", new Engines(4.0), new Weapons(2, 2.0), new Shields(4.0));

		// engines 4 * 1 / 2, weapons 3 * 3 / 4, shields don't improve, and there is no cargo bay
		assertEquals(42.5, type.upgradeCost(new TechLevels(1.0, 1.0, 2.0, 0.0), new TechLevels(2.0, 4.0, 1.0, 3.0)));
	}

}
