package galaxy.context;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.order.CancelRoute;
import galaxy.order.QuitGame;
import galaxy.order.SetRoute;
import galaxy.phase.StandardTurn;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class RoutesTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet home = Fixtures.developedPlanet(red);
	private final Planet colony = Fixtures.developedPlanet(red);
	private final Planet foreign = Fixtures.developedPlanet(green);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, colony, foreign)), shipGroups, new Productions());

	@Test
	void should_keep_one_route_for_each_kind() {
		game.give(new SetRoute(red, home, new EmptyCargo(), colony));
		game.give(new SetRoute(red, home, new Capital(), colony));
		game.give(new SetRoute(red, home, new Capital(), foreign));

		assertEquals(List.of(new Route(home, new Capital(), foreign), new Route(home, new EmptyCargo(), colony)), game.routes().from(home));
		assertEquals(List.of(), game.routes().from(colony));
	}

	@Test
	void quantity_should_not_matter() {
		game.give(new SetRoute(red, home, new Capital(5.0), colony));
		game.give(new SetRoute(red, home, new Capital(7.0), foreign));
		assertEquals(List.of(new Route(home, new Capital(), foreign)), game.routes().from(home));

		game.give(new CancelRoute(red, home, new Capital(9.0)));
		assertEquals(List.of(), game.routes().from(home));
	}

	@Test
	void should_cancel_only_the_given_kind() {
		game.give(new SetRoute(red, home, new Capital(), colony));
		game.give(new SetRoute(red, home, new Materials(), colony));

		game.give(new CancelRoute(red, home, new Capital()));
		game.give(new CancelRoute(red, home, new Colonists()));

		assertEquals(List.of(new Route(home, new Materials(), colony)), game.routes().from(home));
	}

	@Test
	void should_know_where_the_routes_of_a_race_lead() {
		game.give(new SetRoute(red, home, new Capital(), foreign));

		assertTrue(game.routes().lead(red, new Capital(), foreign));
		assertFalse(game.routes().lead(red, new Materials(), foreign));
		assertFalse(game.routes().lead(red, new Capital(), colony));
		assertFalse(game.routes().lead(green, new Capital(), foreign));
	}

	@Test
	void should_refuse_routes_from_planets_of_others() {
		game.routes().set(new Route(foreign, new Capital(), home));

		assertThrows(IllegalStateException.class, () -> game.give(new SetRoute(red, foreign, new Capital(), colony)));
		assertThrows(IllegalStateException.class, () -> game.give(new CancelRoute(red, foreign, new Capital())));
		assertThrows(IllegalStateException.class, () -> game.give(new SetRoute(red, Fixtures.emptyPlanet(), new Capital(), home)));
		assertEquals(List.of(new Route(foreign, new Capital(), home)), game.routes().from(foreign));
	}

	@Test
	void should_end_when_the_planet_is_bombed_out() {
		game.give(new SetRoute(red, home, new Capital(), colony));
		game.give(new SetRoute(red, colony, new EmptyCargo(), home));
		shipGroups.orbit(new ShipGroup(green, Fixtures.battleship(), 100), home);

		new StandardTurn(new Random(1)).execute(game);

		assertTrue(home.owner().isEmpty());
		assertEquals(List.of(), game.routes().from(home));
		assertEquals(1, game.routes().from(colony).size());
	}

	@Test
	void should_end_when_the_race_leaves() {
		game.give(new SetRoute(red, home, new Capital(), colony));
		game.give(new QuitGame(red));

		StandardTurn turn = new StandardTurn(new Random(1));
		for (int i = 0; i < 4; i++) {
			turn.execute(game);
		}

		assertFalse(game.races().playing().contains(red));
		assertEquals(List.of(), game.routes().from(home));
	}
}
