package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.*;
import galaxy.context.*;
import galaxy.phase.*;
import galaxy.planet.*;
import galaxy.ship.*;
import galaxy.upgrade.HighestLevel;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The fleet has a fast group that flies 20 a turn and holds nothing, and a slow one that flies 5 and holds
 * 15 per ship.
 */
class FleetOrdersTest {

	private static final String FLEET = "Fleet";

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = Fixtures.developedPlanet(red);
	private final Planet away = planetAt(31.0);
	private final Planet remote = planetAt(400.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, away, remote)), shipGroups, new Productions());
	private final ShipGroup fast = orbiting(new ShipType("Fast", new Engines(10.0)), 3);
	private final ShipGroup slow = orbiting(new ShipType("Slow", new Engines(10.0), new Shields(20.0), new CargoBay(10.0)), 2);

	@BeforeEach
	void setup() {
		game.give(new JoinFleet(red, fast, FLEET));
		game.give(new JoinFleet(red, slow, FLEET));
	}

	@Test
	void should_travel_and_arrive_together() {
		assertEquals(20.0, fast.speed());
		assertEquals(5.0, slow.speed());
		game.give(new SendFleet(red, FLEET, away));
		new SendShipGroupsPhase().execute(game);

		// 30 away at a speed of 5
		for (int turn = 1; turn <= 5; turn++) {
			new MovePhase().execute(game);
			assertEquals(2, shipGroups.inHyperspace().size());
		}
		new MovePhase().execute(game);
		assertEquals(List.of(fast, slow), shipGroups.atPlanet(away));
	}

	@Test
	void should_be_faster_without_the_slowest_group() {
		game.give(new SendFleet(red, FLEET, away));
		new SendShipGroupsPhase().execute(game);
		new MovePhase().execute(game);

		game.give(new LeaveFleet(red, slow));
		new MovePhase().execute(game);
		new MovePhase().execute(game);

		assertEquals(List.of(fast), shipGroups.atPlanet(away));
		assertEquals(List.of(slow), shipGroups.inHyperspace().stream().map(state -> state.group()).toList());
	}

	@Test
	void should_cancel_the_launch() {
		game.give(new SendFleet(red, FLEET, away));
		game.give(new SendFleet(red, FLEET, home));

		assertEquals(List.of(fast, slow), shipGroups.atPlanet(home));
		assertEquals(2, shipGroups.fleet(red, FLEET).size());
	}

	@Test
	void should_not_send_if_one_group_cannot_leave() {
		ShipGroup fort = orbiting(Fixtures.orbitalFort(), 1);
		game.give(new JoinFleet(red, fort, FLEET));
		refused(new SendFleet(red, FLEET, away));
		game.give(new LeaveFleet(red, fort));

		refused(new SendFleet(red, FLEET, remote));
		refused(new SendFleet(green, FLEET, away));

		improve();
		game.give(new UpgradeShipGroup(red, fast, new HighestLevels()));
		refused(new SendFleet(red, FLEET, away));
		assertTrue(shipGroups.launched().isEmpty());
	}

	@Test
	void should_upgrade_all_groups_if_there_is_enough_effort() {
		improve();

		game.give(new UpgradeFleet(red, FLEET, new HighestLevel(Tech.ENGINES)));

		assertEquals(1.1, fast.techLevels().engines().value(), 1e-9);
		assertEquals(1.1, slow.techLevels().engines().value(), 1e-9);
		assertEquals(2, shipGroups.upgrading().size());
		assertEquals(2, shipGroups.fleet(red, FLEET).size());
	}

	@Test
	void groups_should_get_the_same_part_of_an_upgrade_that_costs_too_much() {
		improve();
		home.spend(home.effort().value() - 10.0);

		game.give(new UpgradeFleet(red, FLEET, new HighestLevel(Tech.ENGINES)));

		double level = fast.techLevels().engines().value();
		assertTrue(level > 1.0 && level < 1.1);
		assertEquals(level, slow.techLevels().engines().value(), 1e-9);
	}

	@Test
	void should_refuse_an_upgrade_that_does_nothing_for_one_group() {
		refused(new UpgradeFleet(red, FLEET, new HighestLevels()));

		improve();
		refused(new UpgradeFleet(red, FLEET, new HighestLevel(Tech.CARGO)));
		assertTrue(shipGroups.upgrading().isEmpty());
		assertEquals(1000.0, home.effort().value(), 1e-9);
	}

	@Test
	void should_share_the_stock_by_free_space() {
		ShipGroup half = orbiting(Fixtures.freighter(), 2);
		half.load(new Materials(15.0));
		ShipGroup other = orbiting(Fixtures.freighter(), 1);
		other.load(new Colonists(1.0));
		game.give(new JoinFleet(red, half, FLEET));
		game.give(new JoinFleet(red, other, FLEET));
		home.unloadMaterials(new Materials(15.0));

		game.give(new LoadFleet(red, FLEET, new Materials()));

		// 30 and 15 free
		assertEquals(10.0, slow.cargo().quantity(), 1e-9);
		assertEquals(20.0, half.cargo().quantity(), 1e-9);
		assertEquals(new Colonists(1.0), other.cargo());
		assertEquals(new EmptyCargo(), fast.cargo());
		assertEquals(0.0, home.materials().quantity(), 1e-9);
	}

	@Test
	void should_load_no_more_than_fits() {
		home.unloadMaterials(new Materials(100.0));

		game.give(new LoadFleet(red, FLEET, new Materials()));

		assertEquals(30.0, slow.cargo().quantity(), 1e-9);
		assertEquals(70.0, home.materials().quantity(), 1e-9);
		refused(new LoadFleet(red, FLEET, new Materials()));
	}

	@Test
	void should_count_a_fleet_as_full_despite_a_rounding_error() {
		home.unloadMaterials(new Materials(100.0));
		slow.load(new Materials(Math.nextDown(30.0)));

		refused(new LoadFleet(red, FLEET, new Materials()));
		assertEquals(100.0, home.materials().quantity());
	}

	@Test
	void should_refuse_to_load_nothing_or_elsewhere() {
		refused(new LoadFleet(red, FLEET, new Materials()));
		refused(new LoadFleet(red, FLEET, new EmptyCargo()));

		home.unloadMaterials(new Materials(100.0));
		home.changeOwner(green);
		refused(new LoadFleet(red, FLEET, new Materials()));
		assertEquals(new EmptyCargo(), slow.cargo());
	}

	@Test
	void should_unload_everything_and_settle() {
		refused(new UnloadFleet(red, FLEET));
		ShipGroup supplies = arrivedWith(new Materials(5.0));
		slow.load(new Colonists(10.0));
		send(slow);

		game.give(new UnloadFleet(red, FLEET));

		assertEquals(Optional.of(red), away.owner());
		assertEquals(80.0, away.population().value());
		assertEquals(5.0, away.materials().quantity());
		assertEquals(new EmptyCargo(), slow.cargo());
		assertEquals(new EmptyCargo(), supplies.cargo());
	}

	@Test
	void should_unload_nothing_if_one_group_cannot() {
		ShipGroup supplies = arrivedWith(new Materials(5.0));
		slow.load(new Colonists(10.0));
		send(slow);
		away.changeOwner(green);

		refused(new UnloadFleet(red, FLEET));

		assertEquals(new Colonists(10.0), slow.cargo());
		assertEquals(new Materials(5.0), supplies.cargo());
	}

	@Test
	void routes_and_automatic_unloading_should_leave_fleets_alone() {
		home.unloadMaterials(new Materials(100.0));
		game.give(new SetRoute(red, home, new Materials(), away));
		game.give(new SetRoute(red, home, new Colonists(), home));
		game.give(new ChangeAutoUnload(red, true));
		new LoadCargo().execute(game);
		assertTrue(shipGroups.launched().isEmpty());
		assertEquals(new EmptyCargo(), slow.cargo());

		slow.load(new Colonists(1.0));
		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new Colonists(1.0), slow.cargo());

		game.give(new DisbandFleet(red, FLEET));
		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new EmptyCargo(), slow.cargo());
		new LoadCargo().execute(game);
		assertEquals(1, shipGroups.launched().size());
	}

	/**
	 * Every level of the race goes up from 1.0 to 1.1.
	 */
	private void improve() {
		for (Tech tech : Tech.values()) {
			red.research(tech, 0.1);
		}
	}

	/**
	 * A new group of the fleet, which is then only at the other planet.
	 */
	private ShipGroup arrivedWith(Cargo cargo) {
		game.give(new DisbandFleet(red, FLEET));
		ShipGroup group = new ShipGroup(red, Fixtures.freighter());
		group.load(cargo);
		shipGroups.orbit(group, away);
		game.give(new JoinFleet(red, group, FLEET));
		return group;
	}

	private void send(ShipGroup group) {
		shipGroups.launch(group, away);
		shipGroups.enterHyperspace(group);
		shipGroups.arrive(group);
		game.give(new JoinFleet(red, group, FLEET));
	}

	private void refused(Order order) {
		assertThrows(RuntimeException.class, () -> game.give(order));
	}

	private ShipGroup orbiting(ShipType type, int ships) {
		ShipGroup group = new ShipGroup(red, type, ships);
		shipGroups.orbit(group, home);
		return group;
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 2.0), new Size(1000.0), new Resources(10.0));
	}
}
