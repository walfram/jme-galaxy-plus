package galaxy.plus.game;

import galaxy.context.GameContext;
import galaxy.plus.menu.GameOptions;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
