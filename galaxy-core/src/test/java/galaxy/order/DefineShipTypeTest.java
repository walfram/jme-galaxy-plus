package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DefineShipTypeTest {

	@Test
	void should_define_ship_type() {
		Race race = new Race("foo");

		assertEquals(0, race.shipTypes().size());

		ShipType shipType = Fixtures.drone();

		Order order = new DefineShipType(race, shipType);
		assertDoesNotThrow(() -> order.applyTo(new GameContext()));

		assertEquals(1, race.shipTypes().size());
	}

	@Test
	void should_refuse_a_name_already_in_use() {
		Race race = new Race("foo");
		new DefineShipType(race, Fixtures.drone()).applyTo(new GameContext());

		// also called "drone", but another design
		Order duplicate = new DefineShipType(race, Fixtures.droneMk2());

		assertThrows(IllegalStateException.class, () -> duplicate.applyTo(new GameContext()));
		assertEquals(Fixtures.drone(), race.shipType("drone"));
	}

	@Test
	void should_refuse_an_impossible_design() {
		Race race = new Race("foo");
		Order impossible = new DefineShipType(race, new ShipType("Nothing", new Engines()));

		assertThrows(IllegalArgumentException.class, () -> impossible.applyTo(new GameContext()));
		assertEquals(0, race.shipTypes().size());
	}

	@Test
	void should_refuse_a_blank_name() {
		Race race = new Race("foo");
		Order nameless = new DefineShipType(race, Fixtures.drone().renamed(" "));

		assertThrows(IllegalArgumentException.class, () -> nameless.applyTo(new GameContext()));
		assertEquals(0, race.shipTypes().size());
	}

	@Test
	void should_allow_the_same_name_for_different_races() {
		new DefineShipType(new Race("foo"), Fixtures.drone()).applyTo(new GameContext());

		assertDoesNotThrow(() -> new DefineShipType(new Race("bar"), Fixtures.drone()).applyTo(new GameContext()));
	}

}
