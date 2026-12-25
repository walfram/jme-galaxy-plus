package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.*;
import galaxy.order.ChangeAutoUnload;
import galaxy.order.VoteFor;
import galaxy.planet.*;
import galaxy.victory.AllianceVictory;
import galaxy.victory.RequiredShare;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * An alliance needs more than two thirds of the votes. Red's colony grows by 8 percent a turn.
 */
class VictoryCheckTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Planet colony = new Planet(new Coordinates(0.0, 0.0), new Size(9000.0), new Resources(1.0), new PopulationOf(3800.0));
	private final Planet blueHome = Fixtures.developedPlanet(blue);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green, blue)),
			new Planets(List.of(colony, Fixtures.developedPlanet(green), blueHome)), new ShipGroups(), new Productions(),
			new TurnCounter(), new Victory(new AllianceVictory(new RequiredShare(2.0 / 3.0))));
	private final Phase turn = new StandardTurn(new Random(1));

	VictoryCheckTest() {
		colony.changeOwner(red);
		green.noteOrder();
	}

	@Test
	void race_should_win_in_the_turn_it_has_grown_enough() {
		assertFalse(game.victory().isOver());

		turn.execute(game);

		// 4.1 of 6.1 votes are more than two thirds, 3.8 of 5.8 were not
		assertTrue(game.victory().isOver());
		assertEquals(List.of(red.raceId()), game.victory().winners());
	}

	@Test
	void game_should_go_on_until_somebody_wins() {
		colony.clear();

		turn.execute(game);

		assertFalse(game.victory().isOver());
		assertEquals(List.of(), game.victory().winners());
	}

	@Test
	void alliance_should_win_together() {
		colony.clear();
		game.give(new VoteFor(green, blue));
		turn.execute(game);
		assertEquals(List.of(), game.victory().winners());

		game.give(new VoteFor(blue, green));
		turn.execute(game);
		assertEquals(List.of(green.raceId(), blue.raceId()), game.victory().winners());
	}

	@Test
	void should_refuse_orders_and_turns_when_the_game_is_over() {
		turn.execute(game);

		assertThrows(IllegalStateException.class, () -> game.give(new ChangeAutoUnload(green, true)));
		assertFalse(green.unloadsAutomatically());
		assertThrows(IllegalStateException.class, () -> turn.execute(game));
		assertEquals(1, game.turn().number());
	}

	@Test
	void votes_should_go_back_when_the_race_leaves() {
		game.give(new VoteFor(green, blue));
		assertEquals(blue.raceId(), green.votesFor());

		new Departure(blue, game).leave();

		assertEquals(green.raceId(), green.votesFor());
		assertThrows(IllegalStateException.class, () -> game.give(new VoteFor(green, blue)));
	}

	@Test
	void race_should_be_able_to_take_its_votes_back() {
		game.give(new VoteFor(green, blue));
		game.give(new VoteFor(green, green));

		assertEquals(green.raceId(), green.votesFor());
	}
}
