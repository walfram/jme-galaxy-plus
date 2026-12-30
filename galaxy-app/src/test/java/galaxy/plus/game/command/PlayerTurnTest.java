package galaxy.plus.game.command;

import galaxy.order.NamePlanet;
import galaxy.phase.StandardTurn;
import galaxy.plus.saving.Autosave;
import galaxy.plus.saving.SaveFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTurnTest {
	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();

	@Test
	void should_take_back_the_last_order() {
		String before = yard.home().name();
		assertEquals(Optional.empty(), name("Earth"));
		assertEquals(Optional.empty(), name("Mars"));
		assertEquals(Optional.of("naming Mars"), turn.lastOrder());

		turn.undo();
		assertEquals("Earth", turn.galaxy().planet(yard.homeId()).name());
		assertEquals(Optional.of("naming Earth"), turn.lastOrder());

		turn.undo();
		turn.undo();
		assertEquals(before, yard.home().name());
		assertEquals(Optional.empty(), turn.lastOrder());
	}

	@Test
	void should_say_why_an_order_is_refused() {
		assertTrue(name(" ").isPresent());

		assertEquals(Optional.empty(), turn.lastOrder(), "There is nothing to take back");
		assertThrows(IllegalArgumentException.class, () -> turn.perform("a blank name", () -> new NamePlanet(turn.race(), yard.home(), " ")));
	}

	@Test
	void should_keep_the_orders_of_a_turn_that_has_ended() {
		name("Earth");
		new StandardTurn().execute(turn.game());

		turn.end();
		turn.undo();

		assertEquals("Earth", yard.home().name());
		assertEquals(1, turn.game().turn().number());
	}

	@Test
	void should_save_the_game_with_the_orders(@TempDir Path folder) {
		SaveFile file = new SaveFile(folder, "game");
		name("Earth");

		assertEquals(Optional.empty(), turn.saveTo(new Autosave(file)));

		PlayerTurn loaded = new PlayerTurn(file.read().orElseThrow());
		assertEquals("Earth", loaded.game().planets().findById(yard.homeId()).name());
	}

	private Optional<String> name(String name) {
		return turn.give("naming " + name, () -> new NamePlanet(turn.race(), yard.home(), name));
	}
}
