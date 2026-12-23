package galaxy.order;

import galaxy.*;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.ShipGroups;
import galaxy.planet.*;
import galaxy.ship.ShipGroup;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LoadShipGroupTest {

	@Test
	void should_throw_exception_if_no_cargo_available() {
		Race race = new Race("foo");

		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
		planet.changeOwner(race);

		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		Order order = new LoadShipGroup(race, shipGroup, new Colonists(1.0));
		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
	}

	@Test
	void should_load_ship_group_with_colonists() {
		Race race = new Race("foo");

		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1080.0), new IndustryOf(1000.0));
		planet.changeOwner(race);

		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		Order order = new LoadShipGroup(race, shipGroup, new Colonists(1.0));
		assertDoesNotThrow(() -> order.applyTo(context));

		Cargo cargo = shipGroup.cargo();
		assertEquals(1.0, cargo.quantity());
	}

	@Test
	void should_load_ship_group_with_materials() {
		Race race = new Race("foo");

		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
		planet.changeOwner(race);
		planet.unloadMaterials(new Materials(5.0));

		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		new LoadShipGroup(race, shipGroup, new Materials(1.0)).applyTo(context);

		assertEquals(new Materials(1.0), shipGroup.cargo());
		assertEquals(4.0, planet.materials().quantity());
	}

	@Test
	void should_reject_order_without_cargo() {
		Race race = new Race("foo");

		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0));
		planet.changeOwner(race);

		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		Order order = new LoadShipGroup(race, shipGroup, new EmptyCargo());

		assertThrows(IllegalStateException.class, () -> order.applyTo(context));
	}

	@Test
	void should_leave_cargo_on_planet_if_it_does_not_fit() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		for (Cargo cargo : List.of(new Materials(2.0), new Capital(2.0), new Colonists(2.0))) {
			Order order = new LoadShipGroup(race, shipGroup, cargo);
			assertThrows(IllegalArgumentException.class, () -> order.applyTo(context));
		}

		assertStockUntouched(planet);
		assertEquals(new EmptyCargo(), shipGroup.cargo());
	}

	@Test
	void should_leave_cargo_on_planet_if_group_carries_another_kind() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);

		assertRejectsOtherKind(race, planet, new Colonists(0.5), new Materials(0.5));
		assertRejectsOtherKind(race, planet, new Colonists(0.5), new Capital(0.5));
		assertRejectsOtherKind(race, planet, new Materials(0.5), new Colonists(0.5));

		assertStockUntouched(planet);
	}

	private void assertRejectsOtherKind(Race race, Planet planet, Cargo loaded, Cargo requested) {
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler());
		shipGroup.load(loaded);
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));

		Order order = new LoadShipGroup(race, shipGroup, requested);
		assertThrows(IllegalArgumentException.class, () -> order.applyTo(context));
		assertEquals(loaded, shipGroup.cargo());
	}

	/**
	 * Has 5 materials, 5 capital and 10 colonists.
	 */
	private Planet stockedPlanet(Race race) {
		Planet planet = new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(1080.0), new IndustryOf(1005.0));
		planet.changeOwner(race);
		planet.unloadMaterials(new Materials(5.0));
		assertStockUntouched(planet);
		return planet;
	}

	private void assertStockUntouched(Planet planet) {
		assertEquals(5.0, planet.materials().quantity());
		assertEquals(5.0, planet.capital().quantity());
		assertEquals(10.0, planet.colonists().quantity());
	}

}
