package galaxy.ship;

import galaxy.Fixtures;
import galaxy.Race;
import galaxy.Tech;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TechLevelsTest {

	@Test
	void should_not_upgrade_existing_ships_when_race_researches() {
		Race race = new Race("test");
		ShipGroup drones = new ShipGroup(race, Fixtures.drone(), race.techLevels());
		assertEquals(20.0, drones.speed());

		race.research(Tech.ENGINES, 1.0);

		assertEquals(2.0, race.techLevels().engines().value());
		assertEquals(20.0, drones.speed());
	}

	@Test
	void should_not_upgrade_race_when_ships_are_upgraded() {
		Race race = new Race("test");
		ShipGroup drones = new ShipGroup(race, Fixtures.drone(), race.techLevels());

		drones.upgrade(new TechLevels(2.0, 1.0, 1.0, 1.0));

		assertEquals(40.0, drones.speed());
		assertEquals(1.0, race.techLevels().engines().value());
	}

	@Test
	void should_upgrade_only_the_given_tech() {
		TechLevels levels = new TechLevels(1.0, 2.0, 3.0, 4.0);

		assertEquals(new TechLevels(1.5, 2.0, 3.0, 4.0), levels.upgradedBy(Tech.ENGINES, 0.5));
		assertEquals(new TechLevels(1.0, 2.5, 3.0, 4.0), levels.upgradedBy(Tech.WEAPONS, 0.5));
		assertEquals(new TechLevels(1.0, 2.0, 3.5, 4.0), levels.upgradedBy(Tech.SHIELDS, 0.5));
		assertEquals(new TechLevels(1.0, 2.0, 3.0, 4.5), levels.upgradedBy(Tech.CARGO, 0.5));
		assertEquals(new TechLevels(1.0, 2.0, 3.0, 4.0), levels);
	}

	@Test
	void should_never_lower_a_level_when_upgrading_ships() {
		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.droneMk2(), new TechLevels(2.0, 2.0, 2.0, 2.0));

		group.upgrade(new TechLevels(1.0, 3.0, 1.5, 2.5));

		assertEquals(new TechLevels(2.0, 3.0, 2.0, 2.5), group.techLevels());
	}

	@Test
	void should_not_upgrade_components_the_ship_does_not_have() {
		ShipGroup drones = new ShipGroup(new Race("test"), Fixtures.drone(), new TechLevels(1.0, 0.0, 0.0, 0.0));

		drones.upgrade(new TechLevels(2.0, 2.0, 2.0, 2.0));

		assertEquals(new TechLevels(2.0, 0.0, 0.0, 0.0), drones.techLevels());
	}

	@Test
	void should_round_levels_when_upgrading_ships() {
		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.droneMk2());

		group.upgrade(new TechLevels(1.234, 1.236, 1.5, 1.001));

		assertEquals(new TechLevels(1.23, 1.24, 1.5, 1.0), group.techLevels());
	}

	@Test
	void should_upgrade_partly() {
		TechLevels levels = new TechLevels(1.0, 2.0, 3.0, 0.0);

		// a lower level or a missing component stays as it is
		assertEquals(new TechLevels(1.33, 2.67, 3.0, 0.0), levels.partlyUpgradedTo(new TechLevels(2.0, 4.0, 1.0, 0.0), 0.5));
	}
}
