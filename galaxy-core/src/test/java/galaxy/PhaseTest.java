package galaxy;

import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class PhaseTest {

	@Test
	void should_execute_turn() {
		GameContext context = new GameContext();

		Phase turn = new StandardTurn();
		assertDoesNotThrow(() -> turn.execute(context));
	}

	@Test
	void should_count_one_turn_per_run() {
		Race race = new Race("Red");
		Planet home = Fixtures.developedPlanet(race);
		GameContext game = new GameContext(new GalaxyMap(100.0), new Races(List.of(race)), new Planets(List.of(home)), new ShipGroups(), new Productions());
		Phase turn = new StandardTurn();

		turn.execute(game);
		assertEquals(1, game.turn().number());

		turn.execute(game);
		assertEquals(2, game.turn().number());
	}

	@Test
	void should_run_phases_in_order_on_the_same_game() {
		GameContext game = new GameContext();
		List<String> executed = new ArrayList<>();

		Phase turn = new StandardTurn(List.of(
				context -> {
					assertSame(game, context);
					executed.add("first");
				},
				context -> {
					assertSame(game, context);
					executed.add("second");
				}
		));
		turn.execute(game);

		assertEquals(List.of("first", "second"), executed);
	}

}
