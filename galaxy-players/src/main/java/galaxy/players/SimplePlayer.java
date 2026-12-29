package galaxy.players;

import galaxy.context.GameContext;
import galaxy.race.RaceId;

import java.util.List;
import java.util.stream.Stream;

/**
 * Plays by a few habits, well enough to finish a game, and only uses what its race can see. Does nothing once its race has left.
 */
public final class SimplePlayer implements Player {
	private final RaceId raceId;
	private final List<Habit> habits;

	public SimplePlayer(String raceId, List<Habit> habits) {
		this.raceId = new RaceId(raceId);
		this.habits = List.copyOf(habits);
	}

	/**
	 * A player who settles, scouts, does research and attacks.
	 *
	 * @param waveSize how many warships attack together
	 */
	public SimplePlayer(String raceId, int waveSize) {
		this(raceId, List.of(new Settling(), new Scouting(), new Attack(waveSize), new Development()));
	}

	/**
	 * This player with one more habit, which comes first.
	 */
	public SimplePlayer with(Habit habit) {
		return new SimplePlayer(raceId.value(), Stream.concat(Stream.of(habit), habits.stream()).toList());
	}

	@Override
	public void giveOrders(GameContext game) {
		game.races().playing().stream()
				.filter(race -> race.raceId().equals(raceId))
				.forEach(race -> habits.forEach(habit -> habit.act(game, race)));
	}
}
