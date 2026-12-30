package galaxy.plus.snapshot;

import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.game.command.PlayerTurn;
import galaxy.plus.saving.PlayedGame;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GalaxySnapshotTest {
	@Test
	void should_keep_races_that_have_left_so_that_colours_stay() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
		GameContext game = generated.start();
		PlayerTurn turn = new PlayerTurn(new PlayedGame(game, generated.player()));
		GalaxySnapshot before = turn.galaxy();

		game.races().remove(game.races().raceById("Red"));

		assertEquals(before.races(), turn.galaxy().races());
		assertFalse(turn.galaxy().takesOrders());
	}
}
