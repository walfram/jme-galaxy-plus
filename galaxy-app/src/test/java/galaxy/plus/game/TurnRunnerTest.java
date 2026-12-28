package galaxy.plus.game;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.DefineShipType;
import galaxy.order.StartProduction;
import galaxy.plus.menu.GameOptions;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnRunnerTest {

	@Test
	void should_keep_races_that_give_no_orders() {
		GameContext game = new GeneratedGame(new GameOptions(4, 5), 1).start();
		TurnRunner turns = new TurnRunner();
		for (int i = 0; i < 30; i++) {
			turns.play(game);
		}
		assertEquals(30, game.turn().number());
		assertEquals(4, game.races().playing().size());
	}

	@Test
	void should_join_equal_ships_built_in_different_turns() {
		GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
		Race red = game.races().playing().getFirst();
		Planet home = game.planets().ownedBy(red).getFirst();
		ShipType drone = new ShipType("Mice", new Engines(1.0));
		game.give(new DefineShipType(red, drone));
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, drone, game.shipGroups())));

		TurnRunner turns = new TurnRunner();
		turns.play(game);
		int first = game.shipGroups().atPlanet(home).getFirst().groupSize();
		turns.play(game);
		turns.play(game);

		assertEquals(1, game.shipGroups().atPlanet(home).size());
		assertTrue(game.shipGroups().atPlanet(home).getFirst().groupSize() > 2 * first);
	}
}
