package galaxy.fullgame;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.race.RaceId;

import java.io.PrintStream;
import java.util.List;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * Prints only how a game starts and ends.
 */
final class ShortStory implements Story {
	private final PrintStream out;
	private final String title;

	ShortStory(PrintStream out, String title) {
		this.out = out;
		this.title = title;
	}

	@Override
	public void begin(GameContext game) {
		out.printf("%s: %d planets. %s%n", title, game.planets().size(), game.races().playing().stream()
				.map(race -> "%s starts at %s".formatted(race.raceId().value(), planets(game, race)))
				.collect(Collectors.joining(", ")));
	}

	@Override
	public TurnStory turn(GameContext game) {
		return new SilentTurn();
	}

	@Override
	public void end(GameContext game) {
		List<RaceId> winners = game.victory().winners();
		out.printf("%s: %s after turn %d. Planets: %s. Ships: %s%n", title,
				winners.isEmpty() ? "stopped" : "won by " + winners.stream().map(RaceId::value).collect(Collectors.joining(" and ")),
				game.turn().number(),
				perRace(game, race -> game.planets().ownedBy(race).size()),
				perRace(game, race -> ships(game, race)));
	}

	private String perRace(GameContext game, ToIntFunction<Race> count) {
		return game.races().playing().stream()
				.map(race -> "%s %d".formatted(race.raceId().value(), count.applyAsInt(race)))
				.collect(Collectors.joining(", "));
	}

	private String planets(GameContext game, Race race) {
		return game.planets().ownedBy(race).stream()
				.map(Planet::planetId)
				.map(id -> "#" + id.value())
				.collect(Collectors.joining(" "));
	}

	private int ships(GameContext game, Race race) {
		return new WholeMap(game).ships().stream()
				.filter(state -> state.group().owner().equals(race))
				.mapToInt(state -> state.group().groupSize())
				.sum();
	}

	private static final class SilentTurn implements TurnStory {
		@Override
		public void ordered() {
			// nothing to tell
		}

		@Override
		public void played() {
			// nothing to tell
		}
	}
}
