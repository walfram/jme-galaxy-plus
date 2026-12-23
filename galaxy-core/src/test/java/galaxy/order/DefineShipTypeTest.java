package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.context.ShipGroups;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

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
	void should_define_ship_type_with_same_name_if_no_ship_group_exists() {
		ShipType drone = Fixtures.drone();
		Race race = new Race(new RaceId("foo"), new TechLevels(), new ShipTypes(List.of(drone)));

		ShipGroup shipGroup = new ShipGroup(race, drone);
		Planet planet = Fixtures.developedPlanet(race);
		GameContext withDrones = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		Order order = new DefineShipType(race, drone);
		assertThrows(IllegalStateException.class, () -> order.applyTo(withDrones));

		assertDoesNotThrow(() -> order.applyTo(new GameContext()));
	}

}
