package galaxy.context;

import galaxy.Fixtures;
import galaxy.Planet;
import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.state.ShipGroupState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ShipGroupsTest {

	@Test
	void should_list_all_groups_wherever_they_are() {
		ShipGroups groups = new ShipGroups();
		ShipGroup staying = new ShipGroup(new Race("test"), Fixtures.drone());
		ShipGroup leaving = new ShipGroup(new Race("test"), Fixtures.drone());
		groups.orbit(staying, Fixtures.emptyPlanet());
		groups.orbit(leaving, Fixtures.emptyPlanet());
		groups.launch(leaving, Fixtures.emptyPlanet());

		List<ShipGroupState> all = groups.all();
		groups.remove(staying);

		assertEquals(List.of(staying, leaving), all.stream().map(ShipGroupState::group).toList());
		assertEquals(1, groups.all().size());
	}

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
	void should_keep_the_place_in_the_list_when_the_launch_changes() {
		ShipGroups groups = new ShipGroups();
		Race race = new Race("test");
		ShipGroup first = new ShipGroup(race, Fixtures.drone());
		ShipGroup second = new ShipGroup(race, Fixtures.drone());
		Planet planet = Fixtures.emptyPlanet();
		Planet destination = Fixtures.emptyPlanet();
		groups.orbit(first, planet);
		groups.orbit(second, planet);

		groups.launch(first, Fixtures.emptyPlanet());
		groups.launch(first, destination);
		assertEquals(destination, groups.launched().getFirst().destination());
		assertEquals(planet, groups.departurePlanet(first).orElseThrow());

		groups.cancelLaunch(first);
		assertEquals(List.of(first, second), groups.atPlanet(planet));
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
