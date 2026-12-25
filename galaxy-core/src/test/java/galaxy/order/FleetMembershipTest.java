package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.*;
import galaxy.phase.CombatPhase;
import galaxy.phase.StandardTurn;
import galaxy.planet.*;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class FleetMembershipTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = Fixtures.developedPlanet(red);
	private final Planet away = new Planet(new Coordinates(31.0, 2.0), new Size(500.0), new Resources(5.0));
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, away)), shipGroups, new Productions());
	private final ShipGroup drones = orbiting(red, Fixtures.drone(), 5, home);
	private final ShipGroup hauler = orbiting(red, Fixtures.hauler(), 4, home);

	@Test
	void should_start_a_fleet_and_join_it() {
		game.give(new JoinFleet(red, drones, "Strike"));
		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));

		game.give(new JoinFleet(red, hauler, "Strike"));
		assertEquals(List.of(drones, hauler), shipGroups.fleet(red, "Strike"));
		assertEquals(Optional.of("Strike"), shipGroups.fleetOf(hauler));
	}

	@Test
	void group_should_leave_its_fleet_for_another() {
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(red, hauler, "Strike"));

		game.give(new JoinFleet(red, hauler, "Supply"));

		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));
		assertEquals(List.of(hauler), shipGroups.fleet(red, "Supply"));
	}

	@Test
	void fleet_should_end_with_its_last_group() {
		game.give(new JoinFleet(red, drones, "Strike"));

		game.give(new LeaveFleet(red, drones));

		assertFalse(shipGroups.hasFleet(red, "Strike"));
		assertTrue(shipGroups.findPlanet(drones).isPresent());
		refused(new LeaveFleet(red, drones));
	}

	@Test
	void races_should_be_able_to_use_the_same_name() {
		ShipGroup foreign = orbiting(green, Fixtures.drone(), 1, home);
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(green, foreign, "Strike"));

		game.give(new DisbandFleet(green, "Strike"));

		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));
		assertFalse(shipGroups.hasFleet(green, "Strike"));
	}

	@Test
	void should_refuse_what_makes_no_sense() {
		ShipGroup foreign = orbiting(green, Fixtures.drone(), 1, home);
		ShipGroup distant = orbiting(red, Fixtures.drone(), 1, away);
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(red, distant, "Far"));

		refused(new JoinFleet(red, drones, "Strike"));
		refused(new JoinFleet(red, foreign, "Strike"));
		refused(new JoinFleet(red, distant, "Strike"));
		refused(new JoinFleet(red, hauler, " "));
		refused(new LeaveFleet(green, drones));
		refused(new MergeFleets(red, "Strike", "Strike"));
		refused(new MergeFleets(red, "Strike", "Typo"));
		refused(new MergeFleets(red, "Typo", "Strike"));
		refused(new MergeFleets(red, "Strike", "Far"));
		refused(new RenameFleet(red, "Strike", "Far"));
		refused(new RenameFleet(red, "Typo", "New"));
		refused(new RenameFleet(red, "Strike", ""));
		refused(new DisbandFleet(red, "Typo"));
		refused(new DisbandFleet(green, "Strike"));

		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));
		assertEquals(List.of(distant), shipGroups.fleet(red, "Far"));
		assertEquals(Optional.empty(), shipGroups.fleetOf(hauler));
	}

	@Test
	void should_merge_and_rename() {
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(red, hauler, "Supply"));

		game.give(new MergeFleets(red, "Supply", "Strike"));
		assertFalse(shipGroups.hasFleet(red, "Supply"));

		game.give(new RenameFleet(red, "Strike", "All"));
		assertFalse(shipGroups.hasFleet(red, "Strike"));
		assertEquals(List.of(drones, hauler), shipGroups.fleet(red, "All"));
	}

	@Test
	void should_join_only_on_the_same_way() {
		ShipGroup waiting = orbiting(red, Fixtures.drone(), 1, home);
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new SendFleet(red, "Strike", away));
		refused(new JoinFleet(red, waiting, "Strike"));

		game.give(new SendShipGroup(red, waiting, home, away));
		game.give(new JoinFleet(red, waiting, "Strike"));
		assertEquals(2, shipGroups.fleet(red, "Strike").size());
	}

	@Test
	void group_in_upgrade_should_be_able_to_join_at_the_planet() {
		ShipGroup old = new ShipGroup(red, Fixtures.drone(), 1, new TechLevels(0.5, 0.0, 0.0, 0.0));
		shipGroups.orbit(old, home);
		game.give(new UpgradeShipGroup(red, old, new HighestLevels()));
		game.give(new JoinFleet(red, drones, "Strike"));

		game.give(new JoinFleet(red, old, "Strike"));

		assertEquals(2, shipGroups.fleet(red, "Strike").size());
		assertEquals(1, shipGroups.upgrading().size());
	}

	@Test
	void group_sent_alone_should_leave_its_fleet() {
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(red, hauler, "Strike"));

		game.give(new SendShipGroup(red, drones, home, away));

		assertEquals(List.of(hauler), shipGroups.fleet(red, "Strike"));
	}

	@Test
	void ships_split_off_should_be_in_no_fleet() {
		game.give(new JoinFleet(red, drones, "Strike"));

		game.give(new SplitShipGroup(red, drones, 2, new ShipGroupId("scouts")));

		ShipGroup scouts = shipGroups.findById(new ShipGroupId("scouts")).orElseThrow();
		assertEquals(Optional.empty(), shipGroups.fleetOf(scouts));
		// so joining equal groups doesn't undo it
		game.give(new JoinEqualShipGroups(red));
		assertEquals(List.of(2, 3), List.of(scouts.groupSize(), drones.groupSize()));
	}

	@Test
	void equal_groups_should_join_within_their_fleet() {
		ShipGroup more = orbiting(red, Fixtures.drone(), 2, home);
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new JoinFleet(red, more, "Strike"));

		game.give(new JoinEqualShipGroups(red));

		assertEquals(List.of(drones), shipGroups.fleet(red, "Strike"));
		assertEquals(7, drones.groupSize());
	}

	@Test
	void fleet_should_end_when_its_ships_are_destroyed() {
		game.give(new JoinFleet(red, drones, "Strike"));
		orbiting(green, Fixtures.battleship(), 20, home);

		new CombatPhase(new Random(1)).execute(game);

		assertTrue(shipGroups.findById(drones.shipGroupId()).isEmpty());
		assertFalse(shipGroups.hasFleet(red, "Strike"));
		assertEquals(Optional.empty(), shipGroups.fleetOf(drones));
	}

	@Test
	void fleets_should_end_when_the_race_leaves() {
		game.give(new JoinFleet(red, drones, "Strike"));
		game.give(new QuitGame(red));

		StandardTurn turn = new StandardTurn(new Random(1));
		for (int i = 0; i < 4; i++) {
			turn.execute(game);
		}

		assertFalse(shipGroups.hasFleet(red, "Strike"));
		assertEquals(Optional.empty(), shipGroups.fleetOf(drones));
	}

	private void refused(Order order) {
		assertThrows(RuntimeException.class, () -> game.give(order));
	}

	private ShipGroup orbiting(Race owner, ShipType type, int ships, Planet planet) {
		ShipGroup group = new ShipGroup(owner, type, ships);
		shipGroups.orbit(group, planet);
		return group;
	}
}
