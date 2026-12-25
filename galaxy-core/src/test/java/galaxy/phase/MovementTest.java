package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.SendShipGroup;
import galaxy.order.StartProduction;
import galaxy.planet.*;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Drones have a speed of 20, and the map is 100 wide.
 */
class MovementTest {

	private final Race race = new Race("test");
	private final Planet home = planetAt(-40.0);
	private final Phase turn = new StandardTurn();

	@Test
	void should_build_a_ship_send_it_and_see_it_arrive() {
		race.shipTypes().add(Fixtures.drone());
		home.changeOwner(race);
		// 75 away directly, but 25 across the edge
		Planet colony = planetAt(35.0);
		GameContext game = game(colony);
		new StartProduction(race, home, new ShipGroupBuildProduction(home, Fixtures.drone(), game.shipGroups())).applyTo(game);

		turn.execute(game);
		ShipGroup drones = game.shipGroups().atPlanet(home).getFirst();
		new SendShipGroup(race, drones, home, colony).applyTo(game);

		turn.execute(game);
		assertEquals(40.0, game.shipGroups().inHyperspace().getFirst().coordinates().x(), 1e-9);
		assertTrue(game.shipGroups().findPlanet(drones).isEmpty());

		turn.execute(game);
		assertEquals(List.of(drones), game.shipGroups().atPlanet(colony));
	}

	@Test
	void should_arrive_in_the_turn_it_is_sent_when_close_enough() {
		assertEquals(1, turnsToTravel(20.0));
	}

	@Test
	void should_arrive_when_short_by_a_rounding_error() {
		assertEquals(1, turnsToTravel(20.004));
	}

	@Test
	void should_need_another_turn_when_short_by_more() {
		assertEquals(2, turnsToTravel(20.006));
	}

	@Test
	void should_arrive_even_if_the_planet_in_range_is_lost_on_the_way() {
		home.changeOwner(race);
		Planet destination = planetAt(-10.0);
		GameContext game = game(destination);
		ShipGroup drones = new ShipGroup(race, Fixtures.drone());
		game.shipGroups().orbit(drones, home);
		new SendShipGroup(race, drones, home, destination).applyTo(game);

		turn.execute(game);
		home.changeOwner(new Race("other"));
		turn.execute(game);

		assertEquals(List.of(drones), game.shipGroups().atPlanet(destination));
	}

	private int turnsToTravel(double distance) {
		home.changeOwner(race);
		Planet destination = planetAt(-40.0 + distance);
		GameContext game = game(destination);
		ShipGroup drones = new ShipGroup(race, Fixtures.drone());
		game.shipGroups().orbit(drones, home);
		new SendShipGroup(race, drones, home, destination).applyTo(game);

		int turns = 0;
		while (game.shipGroups().atPlanet(destination).isEmpty() && turns < 10) {
			turn.execute(game);
			turns++;
		}
		return turns;
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
	}

	private GameContext game(Planet other) {
		return new GameContext(new GalaxyMap(100.0), new Races(List.of(race)), new Planets(List.of(home, other)), new ShipGroups(), new Productions());
	}

}
