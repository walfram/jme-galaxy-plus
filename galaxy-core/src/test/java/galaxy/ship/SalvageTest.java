package galaxy.ship;

import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SalvageTest {
	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new CargoBay(10.0));

	@Test
	void should_leave_only_materials_without_research() {
		assertSalvage(0.0, 40.0, new EmptyCargo(), 1.0);
	}

	@Test
	void should_leave_more_capital_with_better_cargo_technology() {
		assertSalvage(20.0, 20.0, new EmptyCargo(), 2.0);
		assertSalvage(30.0, 10.0, new EmptyCargo(), 4.0);
	}

	@Test
	void should_round_the_level_of_the_race() {
		assertSalvage(20.0, 20.0, new EmptyCargo(), 2.004);
	}

	@Test
	void should_turn_cargo_into_materials_but_lose_colonists() {
		assertSalvage(20.0, 23.0, new Capital(3.0), 2.0);
		assertSalvage(20.0, 23.0, new Materials(3.0), 2.0);
		assertSalvage(20.0, 20.0, new Colonists(3.0), 2.0);
	}

	private void assertSalvage(double capital, double materials, Cargo cargo, double reached) {
		Salvage salvage = new Salvage(HAULER, 2, cargo, new TechLevels(1.0, 1.0, 1.0, reached));

		assertEquals(capital, salvage.capital().quantity(), 1e-9);
		assertEquals(materials, salvage.materials().quantity(), 1e-9);
	}
}
