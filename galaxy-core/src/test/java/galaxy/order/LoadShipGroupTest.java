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
import galaxy.state.Launched;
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
	void should_load_what_is_there_if_more_is_requested() {
		assertLoads(new Colonists(10.0), new Colonists(12.0));
		assertLoads(new Capital(5.0), new Capital(12.0));
		assertLoads(new Materials(5.0), new Materials(12.0));
	}

	private void assertLoads(Cargo expected, Cargo requested) {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.freighter());

		load(shipGroup, planet, requested);

		assertEquals(expected, shipGroup.cargo());
		assertEquals(expected instanceof Colonists ? 0.0 : 10.0, planet.colonists().quantity());
		assertEquals(expected instanceof Capital ? 0.0 : 5.0, planet.capital().quantity());
		assertEquals(expected instanceof Materials ? 0.0 : 5.0, planet.materials().quantity());
	}

	@Test
	void should_refuse_more_than_fits_even_if_the_stock_would_fit() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.freighter());

		assertThrows(IllegalArgumentException.class, () -> load(shipGroup, planet, new Materials(16.0)));

		assertStockUntouched(planet);
		assertEquals(new EmptyCargo(), shipGroup.cargo());
	}

	@Test
	void should_trim_a_rounding_excess_per_ship() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.hauler(), 2);

		assertThrows(IllegalArgumentException.class, () -> load(shipGroup, planet, new Materials(2.12)));
		load(shipGroup, planet, new Materials(2.11));

		assertEquals(new Materials(2.1), shipGroup.cargo());
	}

	@Test
	void should_top_up_a_partly_loaded_group_until_it_is_full() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.freighter());
		shipGroup.load(new Colonists(11.0));

		assertThrows(IllegalArgumentException.class, () -> load(shipGroup, planet, new Colonists(5.0)));
		load(shipGroup, planet, new Colonists(4.0));

		assertEquals(new Colonists(15.0), shipGroup.cargo());
		assertEquals(6.0, planet.colonists().quantity());
		assertThrows(IllegalArgumentException.class, () -> load(shipGroup, planet, new Colonists(0.001)));
	}

	@Test
	void should_refuse_less_than_the_smallest_amount_per_ship() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.freighter(), 100);

		assertThrows(IllegalArgumentException.class, () -> load(shipGroup, planet, new Materials(0.98)));
		assertStockUntouched(planet);

		load(shipGroup, planet, new Materials(1.0));
		assertEquals(new Materials(1.0), shipGroup.cargo());
	}

	@Test
	void should_load_a_group_that_is_about_to_leave() {
		Race race = new Race("foo");
		Planet planet = stockedPlanet(race);
		ShipGroup shipGroup = new ShipGroup(race, Fixtures.freighter());
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new Launched(shipGroup, planet, Fixtures.emptyPlanet()))));

		new LoadShipGroup(race, shipGroup, new Materials(5.0)).applyTo(context);

		assertEquals(new Materials(5.0), shipGroup.cargo());
	}

	private void load(ShipGroup shipGroup, Planet planet, Cargo requested) {
		GameContext context = Fixtures.context(new ShipGroups(Map.of(shipGroup, new InOrbit(shipGroup, planet))));
		new LoadShipGroup(shipGroup.owner(), shipGroup, requested).applyTo(context);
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
