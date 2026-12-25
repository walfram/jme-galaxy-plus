package galaxy.phase;

import galaxy.Diplomacy;
import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.ChangeAutoUnload;
import galaxy.order.QuitGame;
import galaxy.order.UnloadShipGroup;
import galaxy.planet.*;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Red leaves the game, one way or another, while Green goes on giving orders.
 */
class QuitPhasesTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Planet redHome = planetAt(0.0);
	private final Planet greenHome = planetAt(300.0);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(redHome, greenHome)), shipGroups, new Productions());
	private final Phase turn = new StandardTurn(new Random(1337));

	@BeforeEach
	void setup() {
		redHome.changeOwner(red);
		greenHome.changeOwner(green);
		game.productions().start(redHome, red, new CapitalProduction(redHome));
	}

	@Test
	void silent_race_should_leave_in_the_seventh_turn() {
		play(6);
		assertTrue(plays(red));

		play(1);
		assertFalse(plays(red));
		assertTrue(plays(green));
	}

	@Test
	void race_should_leave_in_the_eleventh_turn_after_its_last_order() {
		play(3);
		game.give(new ChangeAutoUnload(red, true));

		play(10);
		assertTrue(plays(red));

		play(1);
		assertFalse(plays(red));
	}

	@Test
	void race_should_leave_in_the_fourth_turn_after_asking_to_quit() {
		game.give(new QuitGame(red));

		play(3);
		assertTrue(plays(red));

		play(1);
		assertFalse(plays(red));
	}

	@Test
	void another_order_should_cancel_quitting() {
		game.give(new QuitGame(red));
		play(3);
		game.give(new ChangeAutoUnload(red, true));

		play(10);

		assertTrue(plays(red));
	}

	@Test
	void planets_of_a_silent_race_should_explode() {
		play(6);
		// after production has used up all others
		redHome.unloadMaterials(new Materials(12.5));

		play(1);

		assertTrue(redHome.size().value() < 1000.0 && redHome.size().value() >= 0.0);
		assertDeserted(redHome);
		assertTrue(redHome.materials().quantity() == 12.5);
	}

	@Test
	void explosion_should_take_no_more_than_the_effort() {
		for (long seed = 0; seed < 200; seed++) {
			Planet colony = new Planet(new Coordinates(0.0, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(80.0), new IndustryOf(40.0));

			colony.explode(new Random(seed));

			assertTrue(colony.size().value() > 950.0 - 1e-9 && colony.size().value() <= 1000.0);
		}
	}

	@Test
	void planets_should_not_explode_when_the_player_asked_to_quit() {
		game.give(new QuitGame(red));

		play(4);

		assertEquals(1000.0, redHome.size().value());
		assertDeserted(redHome);
	}

	@Test
	void others_should_be_able_to_settle_what_is_left() {
		play(7);
		ShipGroup settlers = new ShipGroup(green, Fixtures.hauler());
		settlers.load(new Colonists(1.0));
		shipGroups.orbit(settlers, redHome);

		game.give(new UnloadShipGroup(green, settlers));

		assertEquals(green, redHome.owner().orElseThrow());
		assertEquals(Math.min(8.0, redHome.size().value()), redHome.population().value(), 1e-9);
	}

	@Test
	void ships_should_be_gone_wherever_they_are() {
		ShipGroup orbiting = orbiting(red, redHome);
		ShipGroup launched = orbiting(red, redHome);
		shipGroups.launch(launched, greenHome);
		ShipGroup travelling = orbiting(red, redHome);
		shipGroups.launch(travelling, greenHome);
		shipGroups.enterHyperspace(travelling);
		ShipGroup greens = orbiting(green, greenHome);

		new Departure(red, game).leave();

		assertEquals(1, shipGroups.size());
		assertEquals(List.of(greens), shipGroups.atPlanet(greenHome));
		assertFalse(shipGroups.containsAnyOf(red), orbiting + " should be gone");
	}

	@Test
	void race_without_planets_should_stay_as_long_as_it_has_a_ship() {
		ShipGroup last = orbiting(red, redHome);
		shipGroups.launch(last, greenHome);
		shipGroups.enterHyperspace(last);
		redHome.clear();

		play(1);
		assertTrue(plays(red));

		shipGroups.removeAllOf(red);
		play(1);
		assertFalse(plays(red));
	}

	@Test
	void others_should_not_be_affected() {
		green.declarePeaceTo(red);
		ShipGroup greens = orbiting(green, greenHome);

		play(7);

		assertEquals(green, greenHome.owner().orElseThrow());
		assertEquals(1000.0, greenHome.size().value());
		assertEquals(List.of(greens), shipGroups.atPlanet(greenHome));
		assertEquals(Diplomacy.PEACE, green.statusWith(red));
	}

	@Test
	void should_refuse_orders_of_a_race_that_has_left() {
		play(7);
		Order late = new ChangeAutoUnload(red, true);

		assertThrows(IllegalStateException.class, () -> game.give(late));
		assertFalse(red.unloadsAutomatically());
	}

	@Test
	void game_should_be_over_when_nobody_is_left() {
		for (int i = 0; i < 7; i++) {
			assertFalse(game.victory().isOver());
			turn.execute(game);
		}

		assertEquals(0, game.races().size());
		assertTrue(game.victory().isOver());
		assertEquals(List.of(), game.victory().winners());
		assertThrows(IllegalStateException.class, () -> turn.execute(game));
	}

	private void play(int turns) {
		for (int i = 0; i < turns; i++) {
			game.give(new ChangeAutoUnload(green, false));
			turn.execute(game);
		}
	}

	private boolean plays(Race race) {
		assertNotEquals(game.races().hasQuit(race), game.races().playing().contains(race));
		return game.races().playing().contains(race);
	}

	private void assertDeserted(Planet planet) {
		assertTrue(planet.owner().isEmpty());
		assertEquals(0.0, planet.population().value());
		assertEquals(0.0, planet.colonists().quantity());
		assertEquals(0.0, planet.industry().value());
		assertEquals(0.0, planet.capital().quantity());
		assertTrue(game.productions().atPlanet(planet).isEmpty());
	}

	private ShipGroup orbiting(Race owner, Planet planet) {
		ShipGroup group = new ShipGroup(owner, Fixtures.drone());
		shipGroups.orbit(group, planet);
		return group;
	}

	private Planet planetAt(double x) {
		return new Planet(new Coordinates(x, 0.0), new Size(1000.0), new Resources(10.0), new PopulationOf(1000.0), new IndustryOf(1000.0));
	}
}
