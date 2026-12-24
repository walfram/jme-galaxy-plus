package galaxy.order;

import galaxy.*;
import galaxy.context.GameContext;
import galaxy.production.CapitalProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RemoveShipTypeTest {

	private final Race race = new Race("foo");
	private final Race other = new Race("bar");
	private final Planet planet = Fixtures.developedPlanet(race);
	private final ShipType drone = Fixtures.drone();
	private final GameContext context = new GameContext();

	@BeforeEach
	void defineDrones() {
		race.shipTypes().add(drone);
		other.shipTypes().add(drone);
	}

	@Test
	void should_free_the_name_for_another_design() {
		remove(drone);

		new DefineShipType(race, Fixtures.droneMk2()).applyTo(context);
		assertEquals(Fixtures.droneMk2(), race.shipType("drone"));
	}

	@Test
	void should_refuse_while_ships_exist_wherever_they_are() {
		ShipGroup drones = new ShipGroup(race, drone);
		context.shipGroups().orbit(drones, planet);
		shouldRefuse();

		context.shipGroups().launch(drones, Fixtures.emptyPlanet());
		shouldRefuse();

		context.shipGroups().enterHyperspace(drones);
		shouldRefuse();
	}

	@Test
	void should_refuse_while_ships_are_being_built() {
		new StartProduction(race, planet, new ShipGroupBuildProduction(planet, drone, context.shipGroups())).applyTo(context);
		shouldRefuse();

		new StartProduction(race, planet, new CapitalProduction(planet)).applyTo(context);
		assertDoesNotThrow(() -> remove(drone));
	}

	@Test
	void should_ignore_ships_and_productions_of_other_races() {
		Planet foreign = Fixtures.developedPlanet(other);
		context.shipGroups().orbit(new ShipGroup(other, drone), foreign);
		new StartProduction(other, foreign, new ShipGroupBuildProduction(foreign, drone, context.shipGroups())).applyTo(context);

		remove(drone);

		assertFalse(race.shipTypes().contains(drone));
		assertTrue(other.shipTypes().contains(drone));
	}

	@Test
	void should_refuse_an_unknown_ship_type() {
		assertThrows(IllegalArgumentException.class, () -> remove(Fixtures.cruiser()));
		// same name as the defined one, but another design
		assertThrows(IllegalArgumentException.class, () -> remove(Fixtures.droneMk2()));
		assertTrue(race.shipTypes().contains(drone));
	}

	private void shouldRefuse() {
		assertThrows(IllegalStateException.class, () -> remove(drone));
		assertTrue(race.shipTypes().contains(drone));
	}

	private void remove(ShipType shipType) {
		new RemoveShipType(race, shipType).applyTo(context);
	}

}
