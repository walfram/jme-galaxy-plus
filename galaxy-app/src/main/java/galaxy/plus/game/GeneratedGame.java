package galaxy.plus.game;

import galaxy.context.GameContext;
import galaxy.race.RaceId;
import galaxy.victory.AllianceVictory;
import galaxy.victory.RequiredShare;
import generator.NewGame;
import generator.classic.ClassicGeneratedPlanets;

import java.util.List;

/**
 * A new game on a generated map. The same options and seed always give the same game.
 */
public record GeneratedGame(GameOptions options, long seed) {
	private static final List<String> RACES = List.of(
			"Red", "Green", "Blue", "Yellow", "Orange", "Purple", "White", "Black", "Silver", "Gold");

	/**
	 * As many races as there are names.
	 */
	public static final int MOST_RACES = RACES.size();

	/**
	 * The race of the person at the screen.
	 */
	public RaceId player() {
		return new RaceId(RACES.getFirst());
	}

	/**
	 * @throws IllegalArgumentException if there are more than {@link #MOST_RACES}
	 */
	public GameContext start() {
		if (options.races() > MOST_RACES) {
			throw new IllegalArgumentException("There can be at most %d races, but got %d".formatted(MOST_RACES, options.races()));
		}
		return new NewGame(
				RACES.subList(0, options.races()),
				new ClassicGeneratedPlanets(options.races(), options.planetsPerRace(), seed),
				new AllianceVictory(new RequiredShare(2.0 / 3.0))
		).start();
	}
}
