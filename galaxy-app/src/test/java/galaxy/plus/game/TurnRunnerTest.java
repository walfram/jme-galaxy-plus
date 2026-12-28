package galaxy.plus.game;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.order.StartProduction;
import galaxy.plus.menu.GameOptions;
import galaxy.production.CapitalProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.race.RaceId;
import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnRunnerTest {

	@Test
	void should_keep_races_that_give_no_orders() {
		GameContext game = new GeneratedGame(new GameOptions(4, 5), 1).start();
		TurnRunner turns = new TurnRunner(List.of());
		for (int i = 0; i < 30; i++) {
			turns.play(game);
		}
		assertEquals(30, game.turn().number());
		assertEquals(4, game.races().playing().size());
	}

	@Test
	void should_let_only_the_opponents_play_by_themselves() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(3, 10), 1);
		GameContext game = generated.start();
		List<RaceId> races = game.races().playing().stream().map(Race::raceId).toList();
		TurnRunner turns = new TurnRunner(new Opponents(races, generated.player()).players());
		for (int i = 0; i < 15; i++) {
			turns.play(game);
		}

		assertEquals(0, game.races().raceById("Red").shipTypes().all().size());
		for (String opponent : List.of("Green", "Blue")) {
			assertTrue(game.planets().ownedBy(game.races().raceById(opponent)).size() > 3, opponent + " has settled free planets");
		}
	}

	@Test
	void should_play_the_turn_although_an_opponent_makes_a_mistake() {
		GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
		Race green = game.races().playing().getLast();
		Planet foreign = game.planets().ownedBy(game.races().playing().getFirst()).getFirst();

		new TurnRunner(List.of(played -> played.give(new StartProduction(green, foreign, new CapitalProduction(foreign))))).play(game);

		assertEquals(1, game.turn().number());
	}

	@Test
	void should_join_equal_ships_built_in_different_turns() {
		GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
		Race red = game.races().playing().getFirst();
		Planet home = game.planets().ownedBy(red).getFirst();
		ShipType drone = new ShipType("Mice", new Engines(1.0));
		game.give(new DefineShipType(red, drone));
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, drone, game.shipGroups())));

		TurnRunner turns = new TurnRunner(List.of());
		turns.play(game);
		int first = game.shipGroups().atPlanet(home).getFirst().groupSize();
		turns.play(game);
		turns.play(game);

		assertEquals(1, game.shipGroups().atPlanet(home).size());
		assertTrue(game.shipGroups().atPlanet(home).getFirst().groupSize() > 2 * first);
	}
}
