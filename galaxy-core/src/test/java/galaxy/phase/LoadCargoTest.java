package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.context.*;
import galaxy.order.CancelRoute;
import galaxy.order.SendShipGroup;
import galaxy.order.SetRoute;
import galaxy.planet.*;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A freighter holds 15. Red reaches 40 far.
 */
class LoadCargoTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = Fixtures.developedPlanet(red);
	private final Planet colony = planetAt(10.0);
	private final Planet mine = planetAt(20.0);
	private final Planet remote = planetAt(300.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, colony, mine, remote)), shipGroups, new Productions());

	@BeforeEach
	void setup() {
		home.unloadColonists(new Colonists(20.0));
		// people for the industry, and 40 more industry than they can use
		home.unloadCapital(new Capital(home.population().value() - home.industry().value() + 40.0));
		home.unloadMaterials(new Materials(100.0));
	}

	@Test
	void should_load_and_launch_each_kind() {
		for (Cargo kind : List.of(new Colonists(), new Capital(), new Materials())) {
			double before = home.stockOf(kind).quantity();
			ShipGroup group = orbiting(Fixtures.freighter(), 1);
			game.give(new SetRoute(red, home, kind, colony));

			load();

			assertTrue(group.cargo().isSameKindAs(kind));
			assertEquals(15.0, group.cargo().quantity(), 1e-9);
			assertEquals(before - 15.0, home.stockOf(kind).quantity(), 1e-9);
			assertSentTo(colony, group);
			game.give(new CancelRoute(red, home, kind));
		}
	}

	@Test
	void should_serve_colonists_then_capital_then_materials_then_empty_ships() {
		game.give(new SetRoute(red, home, new EmptyCargo(), mine));
		game.give(new SetRoute(red, home, new Materials(), colony));
		game.give(new SetRoute(red, home, new Capital(), mine));
		game.give(new SetRoute(red, home, new Colonists(), colony));
		List<ShipGroup> groups = List.of(freighter(), freighter(), freighter(), freighter(), freighter(), freighter());

		load();

		assertEquals(List.of(new Colonists(), new Colonists(), new Capital(), new Capital(), new Capital(), new Materials()), groups.stream().map(group -> group.cargo().share(0.0)).toList());
		// 20 colonists and 40 capital: the last of each takes what is left
		assertEquals(5.0, groups.get(1).cargo().quantity(), 1e-9);
		assertEquals(10.0, groups.get(4).cargo().quantity(), 1e-9);
		assertSentTo(colony, groups.get(0));
		assertSentTo(mine, groups.get(2));
	}

	@Test
	void should_send_empty_ships_if_nothing_else_is_left_for_them() {
		game.give(new SetRoute(red, home, new Colonists(), colony));
		game.give(new SetRoute(red, home, new EmptyCargo(), mine));
		ShipGroup first = orbiting(Fixtures.freighter(), 2);
		ShipGroup second = freighter();

		load();

		assertEquals(new EmptyCargo(), second.cargo());
		assertSentTo(colony, first);
		assertSentTo(mine, second);
	}

	@Test
	void should_top_up_ships_with_the_same_cargo_even_if_there_is_nothing_to_add() {
		game.give(new SetRoute(red, home, new Colonists(), colony));
		ShipGroup half = freighter();
		half.load(new Colonists(10.0));
		ShipGroup large = orbiting(Fixtures.freighter(), 5);
		ShipGroup late = freighter();
		late.load(new Colonists(1.0));

		load();

		assertEquals(15.0, half.cargo().quantity(), 1e-9);
		assertEquals(15.0, large.cargo().quantity(), 1e-9);
		assertEquals(new Colonists(1.0), late.cargo());
		assertSentTo(colony, late);
	}

	@Test
	void should_send_full_ships_with_a_rounding_error_too_much_on_board() {
		game.give(new SetRoute(red, home, new Materials(), colony));
		Cargo tooMuch = new Materials(Math.nextUp(15.0));
		ShipGroup full = new ShipGroup(new ShipGroupId("full"), red, Fixtures.freighter(), 1, new TechLevels(), tooMuch);
		shipGroups.orbit(full, home);

		load();

		assertEquals(tooMuch, full.cargo());
		assertSentTo(colony, full);
	}

	@Test
	void should_leave_ships_with_other_cargo_in_orbit() {
		game.give(new SetRoute(red, home, new Colonists(), colony));
		game.give(new SetRoute(red, home, new EmptyCargo(), colony));
		ShipGroup group = freighter();
		group.load(new Materials(1.0));

		load();

		assertEquals(new Materials(1.0), group.cargo());
		assertStays(group);
	}

	@Test
	void should_not_load_next_to_nothing_into_an_empty_group() {
		mine.changeOwner(red);
		game.give(new SetRoute(red, mine, new Materials(), colony));
		mine.unloadMaterials(new Materials(0.01));
		ShipGroup two = new ShipGroup(red, Fixtures.freighter(), 2);
		shipGroups.orbit(two, mine);
		load();
		assertStays(two);

		mine.unloadMaterials(new Materials(0.001));
		load();
		assertSentTo(colony, two);
		assertEquals(0.011, two.cargo().quantity(), 1e-9);
	}

	@Test
	void should_leave_ships_that_cannot_move_or_carry_and_those_of_others() {
		game.give(new SetRoute(red, home, new Materials(), colony));
		ShipGroup fort = orbiting(Fixtures.orbitalFort(), 1);
		ShipGroup drone = orbiting(Fixtures.drone(), 1);
		ShipGroup foreign = new ShipGroup(green, Fixtures.freighter());
		shipGroups.orbit(foreign, home);

		load();

		for (ShipGroup group : List.of(fort, drone, foreign)) {
			assertStays(group);
			assertEquals(new EmptyCargo(), group.cargo());
		}
	}

	@Test
	void launched_ships_should_follow_their_own_orders() {
		game.give(new SetRoute(red, home, new Materials(), colony));
		ShipGroup group = freighter();
		game.give(new SendShipGroup(red, group, home, mine));

		load();

		assertEquals(new EmptyCargo(), group.cargo());
		assertSentTo(mine, group);
	}

	@Test
	void route_out_of_range_or_to_the_planet_itself_should_wait() {
		game.give(new SetRoute(red, home, new Materials(), remote));
		game.give(new SetRoute(red, home, new Capital(), home));
		ShipGroup group = freighter();

		load();
		assertStays(group);
		assertEquals(new EmptyCargo(), group.cargo());

		// a planet nearby brings it into range
		remote.changeOwner(red);
		load();
		assertSentTo(remote, group);
	}

	@Test
	void freighter_should_go_back_and_forth_without_orders() {
		colony.changeOwner(red);
		game.give(new SetRoute(red, home, new Materials(), colony));
		game.give(new SetRoute(red, colony, new EmptyCargo(), home));
		ShipGroup group = freighter();
		StandardTurn turn = new StandardTurn(new Random(1));

		for (int trip = 1; trip <= 3; trip++) {
			turn.execute(game);
			assertEquals(List.of(group), shipGroups.atPlanet(colony));
			assertEquals(new EmptyCargo(), group.cargo());
			assertEquals(15.0 * trip, colony.materials().quantity(), 1e-9);
			assertEquals(100.0, home.materials().quantity() + colony.materials().quantity(), 1e-9);

			turn.execute(game);
			assertEquals(List.of(group), shipGroups.atPlanet(home));
		}
	}

	private void load() {
		new LoadCargo().execute(game);
	}

	private ShipGroup freighter() {
		return orbiting(Fixtures.freighter(), 1);
	}

	private ShipGroup orbiting(ShipType type, int ships) {
		ShipGroup group = new ShipGroup(red, type, ships);
		shipGroups.orbit(group, home);
		return group;
	}

	private void assertSentTo(Planet destination, ShipGroup group) {
		assertTrue(shipGroups.launched().stream().anyMatch(state -> state.group().equals(group) && state.destination().equals(destination)));
	}

	private void assertStays(ShipGroup group) {
		assertTrue(shipGroups.findPlanet(group).isPresent());
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 2.0), new Size(1000.0), new Resources(10.0));
	}
}
