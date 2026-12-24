package galaxy.context;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ShipGroupsTest {

	@Test
	void test_ship_group_transfer() {
		ShipGroups groups = new ShipGroups();

		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.drone());
		Planet planet = Fixtures.emptyPlanet();

		groups.orbit(group, planet);

		groups.launch(group, Fixtures.emptyPlanet());
		groups.transfer(group);
		assertTrue(groups.launched().isEmpty());
		assertEquals(1, groups.transferring().size());

		groups.completeTransfer(group);
		assertTrue(groups.transferring().isEmpty());
		assertEquals(1, groups.launched().size());
	}

	@Test
	void test_ship_group_upgrade() {
		ShipGroups groups = new ShipGroups();
		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.drone());
		Planet planet = Fixtures.emptyPlanet();

		groups.orbit(group, planet);

		groups.upgrade(group);

		assertTrue(groups.orbiting().isEmpty());
		assertEquals(1, groups.upgrading().size());
		assertEquals(planet, groups.stationedAt(group).orElseThrow());
		assertTrue(groups.findPlanet(group).isEmpty());

		groups.upgrade(group);
		assertEquals(1, groups.upgrading().size());

		groups.completeUpgrade(group);
		assertTrue(groups.upgrading().isEmpty());
		assertEquals(planet, groups.findPlanet(group).orElseThrow());
	}

	@Test
	void should_not_upgrade_a_launched_group() {
		ShipGroups groups = new ShipGroups();
		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.drone());
		groups.orbit(group, Fixtures.emptyPlanet());
		groups.launch(group, Fixtures.emptyPlanet());

		assertTrue(groups.stationedAt(group).isEmpty());
		assertThrows(IllegalStateException.class, () -> groups.upgrade(group));
	}

	@Test
	void test_ship_group_states() {
		ShipGroups groups = new ShipGroups();

		Planet planet = Fixtures.emptyPlanet();
		ShipGroup group = new ShipGroup(new Race("test"), Fixtures.drone());

		groups.orbit(group, planet);

		assertEquals(1, groups.orbiting().size());

		Planet otherPlanet = Fixtures.emptyPlanet();

		groups.launch(group, otherPlanet);
		assertTrue(groups.orbiting().isEmpty());
		assertEquals(1, groups.launched().size());

		groups.enterHyperspace(group);
		assertTrue(groups.launched().isEmpty());
		assertEquals(1, groups.inHyperspace().size());

		groups.arrive(group);
		assertTrue(groups.inHyperspace().isEmpty());
		assertEquals(1, groups.orbiting().size());
	}

}
