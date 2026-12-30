package galaxy.plus.snapshot.report;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.context.GameContext;
import galaxy.context.Visibility;
import galaxy.order.UnloadShipGroup;
import galaxy.phase.StandardTurn;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.PlayerSight;
import galaxy.plus.snapshot.report.ReportLine.Importance;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LastTurnTest {
	private static final ShipType DRONE = new ShipType("Drone", new Engines(1.0));
	private static final ShipType CRUISER = new ShipType("Cruiser", new Engines(20.0), new Weapons(5, 20.0), new Shields(30.0), new CargoBay(0.0));
	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new Weapons(), new Shields(), new CargoBay(10.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().get(1);
	private final Race blue = game.races().playing().getLast();
	private final Planet home = homeOf(red);
	private final Planet free = game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow();

	@Test
	void should_have_nothing_to_report_from_a_quiet_turn() {
		TurnReport report = play();

		assertEquals(new TurnReport(1), report);
		assertFalse(report.isUrgent());
	}

	@Test
	void should_report_attacks_on_the_player_first() {
		orbiting(red, DRONE, 2, home);
		orbiting(green, CRUISER, 3, home);
		green.shipTypes().add(DRONE);
		arriving(green, 4);

		TurnReport report = play();

		assertTrue(report.isUrgent());
		assertEquals("Battle: Green lost 0 of 3 ships", report.lines().getFirst().text());
		assertEquals("Battle: Red lost 2 of 2 ships", report.lines().get(1).text());
		String bombing = report.lines().get(2).text();
		assertTrue(bombing.matches("Green bombed Red: (nobody is left|[\\d.]+ people and [\\d.]+ industry lost)"), bombing);
		assertEquals(home.name(), report.lines().get(2).place());
		assertEquals(Importance.URGENT, report.lines().get(2).importance());
	}

	@Test
	void should_not_call_a_battle_urgent_that_cost_the_player_nothing() {
		orbiting(red, CRUISER, 3, home);
		orbiting(green, DRONE, 1, home);

		TurnReport report = play();

		assertFalse(report.isUrgent());
		assertTrue(report.lines().stream().anyMatch(line -> line.text().equals("Battle: Green lost 1 of 1 ship") && line.concernsPlayer()));
	}

	@Test
	void should_not_call_it_urgent_when_the_player_bombs_others() {
		orbiting(red, CRUISER, 3, homeOf(green));

		TurnReport report = play();

		assertFalse(report.isUrgent());
		assertTrue(report.lines().stream().anyMatch(line -> line.text().startsWith("Red bombed Green") && line.concernsPlayer()));
	}

	@Test
	void should_not_bother_the_player_with_the_wars_of_others() {
		// without weapons nobody shoots at it
		blue.declarePeaceTo(red);
		green.declarePeaceTo(red);
		orbiting(red, DRONE, 1, homeOf(blue));
		orbiting(green, CRUISER, 3, homeOf(blue));

		TurnReport report = play();

		assertFalse(report.isUrgent());
		assertTrue(report.lines().getFirst().text().startsWith("Green bombed Blue"));
		assertFalse(report.lines().getFirst().concernsPlayer());
	}

	@Test
	void should_count_equal_ships_that_arrive_together() {
		arriving(red, 2);
		arriving(red, 3);

		assertEquals(List.of(new ReportLine(home, sight(), "Red: 5 x Drone arrived", Importance.OWN)), play().lines());
	}

	/**
	 * An order takes effect at once, before the turn is played.
	 */
	@Test
	void should_report_colonies_founded_by_orders() {
		settle(red);
		assertEquals(List.of(new ReportLine(free, sight(), "Red has settled this planet", Importance.OWN)), play().lines());
		assertEquals(List.of(), play().lines());
	}

	@Test
	void should_report_foreign_colonies_as_news_of_others() {
		orbiting(red, DRONE, 1, free);
		settle(green);
		assertEquals(List.of(new ReportLine(free, sight(), "Green has settled this planet", Importance.OTHERS)), play().lines());
	}

	@Test
	void should_not_tell_what_the_player_could_not_see() {
		orbiting(green, CRUISER, 3, homeOf(blue));
		settle(green);

		assertEquals(List.of(), play().lines());
	}

	@Test
	void should_tell_everybody_that_a_race_has_left() {
		destroy(blue);
		assertEquals(List.of(new ReportLine("Blue has left the game")), play().lines());
	}

	@Test
	void should_tell_everything_to_a_player_who_only_watches() {
		destroy(red);
		settle(green);

		TurnReport report = play();

		assertEquals(2, report.lines().size());
		assertTrue(report.lines().stream().allMatch(ReportLine::concernsPlayer));
	}

	private Visibility sight() {
		return new PlayerSight(game, generated.player()).visibility();
	}

	private TurnReport play() {
		game.races().playing().forEach(Race::noteSignOfLife);
		new StandardTurn(new Random(1)).execute(game);
		return new LastTurn(game, generated.player()).report();
	}

	private void settle(Race race) {
		ShipGroup settlers = new ShipGroup(race, HAULER);
		settlers.load(new Colonists(1.0));
		game.shipGroups().orbit(settlers, free);
		game.give(new UnloadShipGroup(race, settlers));
	}

	private void destroy(Race race) {
		for (Planet planet : game.planets().ownedBy(race)) {
			planet.clear();
			game.productions().abandon(planet);
		}
	}

	private void orbiting(Race owner, ShipType design, int ships, Planet planet) {
		game.shipGroups().orbit(new ShipGroup(owner, design, ships), planet);
	}

	/**
	 * Ships that reach the player's home in the next turn, from the closest planet.
	 */
	private void arriving(Race owner, int ships) {
		Planet near = game.planets().all().stream().filter(planet -> !planet.equals(home))
				.min(Comparator.comparingDouble(planet -> game.map().distance(planet.coordinates(), home.coordinates()))).orElseThrow();
		ShipGroup group = new ShipGroup(owner, DRONE, ships);
		game.shipGroups().orbit(group, near);
		game.shipGroups().launch(group, home);
	}

	private Planet homeOf(Race race) {
		return game.planets().ownedBy(race).stream().max(Comparator.comparingDouble(planet -> planet.size().value())).orElseThrow();
	}
}
