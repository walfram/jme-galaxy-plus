package galaxy.fullgame;

import galaxy.Diplomacy;
import galaxy.context.GameContext;
import galaxy.order.DiplomacyChange;
import galaxy.order.QuitGame;
import galaxy.order.VoteFor;
import galaxy.players.Development;
import galaxy.players.Habit;
import galaxy.players.Player;
import galaxy.players.SimplePlayer;
import galaxy.race.RaceId;
import galaxy.victory.AllianceVictory;
import galaxy.victory.RequiredShare;
import generator.NewGame;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Three automatic players play from the first turn to the end.
 */
class WholeGameTest {
	private static final int TURN_LIMIT = 300;
	private static final long TOLD_IN_FULL = 1;

	private final SimplePlayer red = new SimplePlayer("Red", 10);
	private final SimplePlayer green = new SimplePlayer("Green", 15);
	private final SimplePlayer blue = new SimplePlayer("Blue", 20);

	@ParameterizedTest
	@ValueSource(longs = {1, 2, 3, 4, 5, 6, 7, 8, 9, 10})
	void one_race_should_win_by_conquest(long seed) {
		GameContext end = play("Conquest", seed, List.of(red, green, blue));

		assertEquals(1, end.victory().winners().size());
		RaceId winner = end.victory().winners().getFirst();
		assertTrue(end.planets().ownedBy(end.races().raceById(winner)).size() > 3, "The winner has more than its first planets");
	}

	@Test
	void allies_should_win_together() {
		GameContext end = play("Alliance", 1, List.of(red.with(allianceWith("Green")), green.with(allianceWith("Red")), blue));

		assertEquals(Set.of(new RaceId("Red"), new RaceId("Green")), Set.copyOf(end.victory().winners()));
	}

	@Test
	void last_race_should_win_when_the_others_quit() {
		// nobody settles or attacks, so that only quitting can end the game
		GameContext end = play("Quitting", 1, List.of(
				new SimplePlayer("Red", List.of(new Development())),
				new SimplePlayer("Green", List.of(new OnTurn(2, (game, race) -> game.give(new QuitGame(race))))),
				new SimplePlayer("Blue", List.of(new OnTurn(5, (game, race) -> game.give(new QuitGame(race)))))
		));

		assertEquals(List.of(new RaceId("Red")), end.victory().winners());
		assertEquals(1, end.races().size());
		// in the 4th turn after the last one asked for it
		assertEquals(9, end.turn().number());
	}

	private Habit allianceWith(String ally) {
		return new OnTurn(0, (game, race) -> {
			game.give(new DiplomacyChange(race, game.races().raceById(ally), Diplomacy.PEACE));
			game.give(new VoteFor(race, game.races().raceById(ally)));
		});
	}

	private GameContext play(String name, long seed, List<Player> players) {
		GameContext start = new NewGame(List.of("Red", "Green", "Blue"), new ClassicGeneratedPlanets(3, 10, seed),
				new AllianceVictory(new RequiredShare(2.0 / 3.0))).start();
		String title = "%s, seed %d".formatted(name, seed);
		Story story = seed == TOLD_IN_FULL ? new FullStory(System.out, title) : new ShortStory(System.out, title);
		GameContext end = new WholeGame(start, players, seed, story).play(TURN_LIMIT);

		assertTrue(end.victory().isOver(), "Seed %d: nobody has won after %d turns".formatted(seed, TURN_LIMIT));
		return end;
	}
}
