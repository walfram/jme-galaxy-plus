package galaxy.plus.snapshot;

import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GameSessionState;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.PlayedGame;
import galaxy.plus.saving.SaveFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GalaxySnapshotTest {
	@TempDir
	private Path unused;

	@Test
	void should_keep_races_that_have_left_so_that_colours_stay() {
		GeneratedGame generated = new GeneratedGame(new GameOptions(3, 5), 1);
		GameContext game = generated.start();
		GameSessionState session = new GameSessionState(new PlayedGame(game, generated.player()), new Autosave(new SaveFile(unused, "game")), () -> {
		});
		GalaxySnapshot before = session.galaxy();

		game.races().remove(game.races().raceById("Red"));

		assertEquals(before.races(), session.galaxy().races());
		assertFalse(session.galaxy().takesOrders());
	}
}
