package galaxy.production;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.ShipGroups;
import galaxy.planet.*;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShipGroupBuildProductionTest {

	@Test
	void test_produce_ships_cruisers() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(750.0),
				new Resources(10.0),
				new PopulationOf(750.0),
				new IndustryOf(750.0)
		);

		planet.changeOwner(new Race("test"));

		ShipGroups shipGroups = new ShipGroups();

		ShipType shipType = Fixtures.cruiser();
		Production production = new ShipGroupBuildProduction(planet, shipType, shipGroups);

		// 1.5 first turn, 1.5 next turn
		// created 1 and 2

		production.produce();
		assertEquals(1, shipGroups.size());

		List<ShipGroup> initial = shipGroups.atPlanet(planet);
		assertEquals(1, initial.getFirst().groupSize());

		production.produce();
		assertEquals(2, shipGroups.size());

		List<ShipGroup> group = shipGroups.atPlanet(planet);
		int total = group.stream().mapToInt(ShipGroup::groupSize).sum();
		assertEquals(3, total);
	}

	@Test
	void test_produce_ships_drones_reduced_resources() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(0.1),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);

		planet.changeOwner(new Race("test"));

		ShipGroups shipGroups = new ShipGroups();

		Production production = new ShipGroupBuildProduction(planet, Fixtures.drone(), shipGroups);
		production.produce();

		assertEquals(1, shipGroups.size());

		List<ShipGroup> group = shipGroups.atPlanet(planet);
		assertEquals(50, group.getFirst().groupSize());
	}

	@Test
	void test_produce_ships_drones() {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);

		planet.changeOwner(new Race("test"));

		ShipGroups shipGroups = new ShipGroups();

		Production production = new ShipGroupBuildProduction(planet, Fixtures.drone(), shipGroups);
		production.produce();

		assertEquals(1, shipGroups.size());

		List<ShipGroup> group = shipGroups.atPlanet(planet);
		assertEquals(99, group.getFirst().groupSize());
	}

	@Test
	void should_build_ships_at_race_tech_levels() {
		Race race = new Race("test");
		race.research(Tech.ENGINES, 0.5);
		race.research(Tech.WEAPONS, 1.0);
		race.research(Tech.SHIELDS, 0.238);
		race.research(Tech.CARGO, 2.0);

		ShipGroup battleCruisers = build(race, Fixtures.battleCruiser());

		assertEquals(new TechLevels(1.5, 2.0, 1.24, 3.0), battleCruisers.techLevels());
	}

	@Test
	void should_build_ships_with_level_zero_for_missing_components() {
		Race race = new Race("test");
		race.research(Tech.ENGINES, 1.0);

		ShipGroup drones = build(race, Fixtures.drone());

		assertEquals(new TechLevels(2.0, 0.0, 0.0, 0.0), drones.techLevels());
		assertEquals(1.0, drones.mass());
		assertEquals(40.0, drones.speed());
	}

	@Test
	void should_finish_a_ship_that_is_short_by_a_rounding_error() {
		// the planet makes 99.0099 mass per turn
		assertEquals(1, shipGroupsAfterOneTurn(99.01).size());
	}

	@Test
	void should_not_finish_a_ship_that_is_short_by_more_than_a_rounding_error() {
		assertEquals(0, shipGroupsAfterOneTurn(99.02).size());
	}

	private ShipGroups shipGroupsAfterOneTurn(double shipMass) {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);
		planet.changeOwner(new Race("test"));

		ShipGroups shipGroups = new ShipGroups();
		new ShipGroupBuildProduction(planet, new ShipType("test", new Engines(shipMass)), shipGroups).produce();
		return shipGroups;
	}

	private static ShipGroup build(Race race, ShipType shipType) {
		Planet planet = new Planet(
				new Coordinates(1, 2),
				new Size(1000.0),
				new Resources(10.0),
				new PopulationOf(1000.0),
				new IndustryOf(1000.0)
		);
		planet.changeOwner(race);

		ShipGroups shipGroups = new ShipGroups();

		Production production = new ShipGroupBuildProduction(planet, shipType, shipGroups);
		while (shipGroups.size() == 0) {
			production.produce();
		}

		return shipGroups.atPlanet(planet).getFirst();
	}

}
