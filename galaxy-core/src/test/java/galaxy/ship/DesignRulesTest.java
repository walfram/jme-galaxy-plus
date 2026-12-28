package galaxy.ship;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The cases of OpenGS's {@code DefineShipType.createShipType}.
 */
class DesignRulesTest {

	@Test
	void should_accept_parts_that_are_missing_or_at_least_1() {
		assertEquals(Optional.empty(), problem(1.0, 0, 0.0, 0.0, 0.0));
		assertEquals(Optional.empty(), problem(0.0, 1, 1.0, 0.0, 0.0));
		assertEquals(Optional.empty(), problem(0.0, 0, 0.0, 1.0, 0.0));
		assertEquals(Optional.empty(), problem(0.0, 0, 0.0, 0.0, 1.0));
		assertEquals(Optional.empty(), problem(49.5, 2, 20.0, 18.5, 1.0));
	}

	@Test
	void should_refuse_parts_between_0_and_1() {
		assertEquals(Optional.of("Engines must be 0 or at least 1"), problem(0.99, 0, 0.0, 0.0, 0.0));
		assertEquals(Optional.of("Caliber must be 0 or at least 1"), problem(1.0, 1, 0.5, 0.0, 0.0));
		assertEquals(Optional.of("Shields must be 0 or at least 1"), problem(1.0, 0, 0.0, 0.01, 0.0));
		assertEquals(Optional.of("Cargo bay must be 0 or at least 1"), problem(1.0, 0, 0.0, 0.0, 0.5));
	}

	@Test
	void should_refuse_guns_without_caliber_and_the_other_way_round() {
		assertEquals(Optional.of("Guns need a caliber of at least 1"), problem(1.0, 3, 0.0, 0.0, 0.0));
		assertEquals(Optional.of("A caliber needs at least one gun"), problem(1.0, 0, 3.0, 0.0, 0.0));
	}

	@Test
	void should_refuse_a_ship_without_parts() {
		assertEquals(Optional.of("The ship needs at least one part"), problem(0.0, 0, 0.0, 0.0, 0.0));
	}

	private Optional<String> problem(double engines, int guns, double caliber, double shields, double cargo) {
		return new DesignRules(new ShipType("Test", new Engines(engines), new Weapons(guns, caliber), new Shields(shields), new CargoBay(cargo))).problem();
	}
}
