package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.context.*;
import galaxy.planet.*;
import galaxy.ship.*;
import galaxy.Tech;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A freighter has a mass of 49.5, so the two of them make 99.
 */
class ScrapShipsTest {
	private static final double DELTA = 1e-9;

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = planet(1000.0);
	private final Planet foreign = planet(1000.0);
	private final Planet empty = planet(0.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, foreign, empty)), shipGroups, new Productions());
	private final ShipGroup haulers = group("haulers", Fixtures.freighter(), 2);

	@BeforeEach
	void setUp() {
		home.changeOwner(red);
		foreign.changeOwner(green);
		shipGroups.orbit(haulers, home);
	}

	@Test
	void should_leave_only_materials_at_cargo_level_1() {
		scrap(haulers);

		assertLeft(home, 99.0, 0.0);
		assertEquals(0, shipGroups.size());
	}

	@Test
	void should_leave_capital_too_at_a_higher_cargo_level_of_the_race() {
		red.research(Tech.CARGO, 1.0);

		scrap(haulers);

		assertLeft(home, 49.5, 49.5);
	}

	@Test
	void should_round_the_cargo_level() {
		red.research(Tech.CARGO, 0.204);

		scrap(haulers);

		assertLeft(home, 99.0 / 1.2, 99.0 - 99.0 / 1.2);
	}

	@Test
	void should_turn_cargo_into_materials_but_lose_colonists() {
		haulers.load(new Capital(20.0));
		scrap(haulers);
		assertLeft(home, 119.0, 0.0);

		ShipGroup second = orbiting("second", home);
		second.load(new Materials(10.0));
		scrap(second);
		assertLeft(home, 119.0 + 109.0, 0.0);

		ShipGroup third = orbiting("third", home);
		third.load(new Colonists(5.0));
		scrap(third);
		assertLeft(home, 119.0 + 109.0 + 99.0, 0.0);
		assertEquals(0.0, home.colonists().quantity());
	}

	@Test
	void should_scrap_at_planets_of_others() {
		red.research(Tech.CARGO, 1.0);

		scrap(orbiting("atForeign", foreign));
		scrap(orbiting("atEmpty", empty));

		assertLeft(foreign, 49.5, 49.5);
		assertEquals(green, foreign.owner().orElseThrow());
		// nobody is there to use the industry
		assertLeft(empty, 49.5, 0.0);
		assertEquals(49.5, empty.capital().quantity(), DELTA);
		assertTrue(empty.owner().isEmpty());
	}

	@Test
	void should_scrap_launched_ships_and_ships_in_upgrade() {
		game.give(new SendShipGroup(red, haulers, home, foreign));
		scrap(haulers);

		ShipGroup old = new ShipGroup(red, Fixtures.freighter(), new TechLevels(0.5, 0.0, 0.5, 0.5));
		shipGroups.orbit(old, home);
		game.give(new UpgradeShipGroup(red, old, new HighestLevels()));
		scrap(old);

		assertLeft(home, 99.0 + 49.5, 0.0);
		assertEquals(0, shipGroups.size());
	}

	@Test
	void should_scrap_a_whole_fleet() {
		ShipGroup more = orbiting("more", home);
		ShipGroup other = orbiting("other", home);
		game.give(new JoinFleet(red, haulers, "Old"));
		game.give(new JoinFleet(red, more, "Old"));

		game.give(new ScrapFleet(red, "Old"));

		assertLeft(home, 198.0, 0.0);
		assertEquals(List.of(other), shipGroups.atPlanet(home));
		assertFalse(shipGroups.hasFleet(red, "Old"));
	}

	@Test
	void should_leave_the_rest_of_the_fleet() {
		ShipGroup more = orbiting("more", home);
		game.give(new JoinFleet(red, haulers, "Old"));
		game.give(new JoinFleet(red, more, "Old"));

		scrap(haulers);

		assertEquals(List.of(more), shipGroups.fleet(red, "Old"));
	}

	@Test
	void should_free_the_ship_type() {
		red.shipTypes().add(haulers.type());
		RemoveShipType removal = new RemoveShipType(red, haulers.type());
		refused(removal);

		scrap(haulers);

		game.give(removal);
	}

	@Test
	void should_refuse_ships_that_are_foreign_or_not_at_a_planet() {
		game.give(new JoinFleet(red, haulers, "Old"));
		refused(new ScrapShipGroup(green, haulers));
		refused(new ScrapFleet(green, "Old"));
		refused(new ScrapFleet(red, "Typo"));

		game.give(new SendFleet(red, "Old", foreign));
		shipGroups.transfer(haulers);
		refused(new ScrapShipGroup(red, haulers));
		refused(new ScrapFleet(red, "Old"));

		shipGroups.completeTransfer(haulers);
		shipGroups.enterHyperspace(haulers);
		refused(new ScrapShipGroup(red, haulers));
		refused(new ScrapFleet(red, "Old"));

		assertEquals(List.of(haulers), shipGroups.fleet(red, "Old"));
		assertLeft(home, 0.0, 0.0);
	}

	@Test
	void should_refuse_ships_already_scrapped() {
		scrap(haulers);

		refused(new ScrapShipGroup(red, haulers));

		assertLeft(home, 99.0, 0.0);
	}

	private void scrap(ShipGroup group) {
		game.give(new ScrapShipGroup(red, group));
	}

	private void refused(Order order) {
		assertThrows(RuntimeException.class, () -> game.give(order));
	}

	private void assertLeft(Planet planet, double materials, double industry) {
		assertEquals(materials, planet.materials().quantity(), DELTA);
		assertEquals(industry, planet.industry().value(), DELTA);
	}

	private ShipGroup orbiting(String id, Planet planet) {
		ShipGroup group = group(id, Fixtures.freighter(), 2);
		shipGroups.orbit(group, planet);
		return group;
	}

	private ShipGroup group(String id, ShipType type, int ships) {
		return new ShipGroup(new ShipGroupId(id), red, type, ships, new TechLevels(), new EmptyCargo());
	}

	private Planet planet(double population) {
		return new Planet(new Coordinates(0.0, 0.0), new Size(1000.0), new Resources(1.0), new PopulationOf(population), new IndustryOf());
	}
}
