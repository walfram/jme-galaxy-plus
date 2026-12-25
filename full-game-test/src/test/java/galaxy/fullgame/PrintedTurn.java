package galaxy.fullgame;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.bombing.BombingResult;

import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Prints one line for each thing that happened in a turn: diplomacy, warships sent out, battles, and planets bombed
 * empty or settled. Prints nothing for a quiet turn, and leaves out transports, because there are so many.
 */
final class PrintedTurn implements TurnStory {
	private final PrintStream out;
	private final GameContext game;
	private final int number;
	private final List<Race> races;
	private final Map<Race, List<String>> attitudes;
	private final Map<Planet, Optional<Race>> owners;

	PrintedTurn(PrintStream out, GameContext game) {
		this.out = out;
		this.game = game;
		this.number = game.turn().number() + 1;
		this.races = game.races().playing();
		this.attitudes = races.stream().collect(Collectors.toMap(Function.identity(), this::attitudes));
		this.owners = new WholeMap(game).planets().stream().collect(Collectors.toMap(Function.identity(), Planet::owner));
	}

	@Override
	public void ordered() {
		for (Race race : races) {
			attitudes(race).stream()
					.filter(attitude -> !attitudes.get(race).contains(attitude))
					.forEach(attitude -> print("%s %s".formatted(name(race), attitude)));
			attacks(race).forEach((destination, ships) -> print("%s sends %d warships to %s".formatted(name(race), ships, destination)));
		}
	}

	@Override
	public void played() {
		game.battles().all().forEach(battle -> print(new BattleLine(battle).text()));
		game.bombings().all().stream()
				.filter(bombing -> bombing.result() == BombingResult.WIPED)
				.forEach(bombing -> print("%s bombs %s until nobody is left".formatted(name(bombing.bomber()), name(bombing.planet()))));
		for (Race race : game.races().playing()) {
			String settled = game.planets().ownedBy(race).stream()
					.filter(planet -> owners.get(planet).filter(race::equals).isEmpty())
					.map(planet -> "#" + planet.planetId().value())
					.collect(Collectors.joining(" "));
			if (!settled.isEmpty()) {
				print("%s settles %s".formatted(name(race), settled));
			}
		}
		races.stream()
				.filter(race -> !game.races().playing().contains(race))
				.forEach(race -> print("%s leaves the game".formatted(name(race))));
	}

	/**
	 * How the race stands to the others, and whether it is leaving.
	 */
	private List<String> attitudes(Race race) {
		Stream<String> relations = races.stream()
				.filter(other -> !other.equals(race))
				.map(other -> "declares %s to %s".formatted(race.statusWith(other).name().toLowerCase(), name(other)));
		Stream<String> vote = Stream.of("votes for " + race.votesFor().value());
		Stream<String> leaving = race.quitCountdown().quitting() ? Stream.of("asks to leave the game") : Stream.of();
		return Stream.of(relations, vote, leaving).flatMap(Function.identity()).toList();
	}

	/**
	 * The number of warships leaving for each planet that isn't the race's own.
	 */
	private Map<String, Integer> attacks(Race race) {
		return game.shipGroups().launched().stream()
				.filter(state -> state.group().owner().equals(race) && state.group().attackValue() > 0.0)
				.filter(state -> state.destination().owner().filter(race::equals).isEmpty())
				.collect(Collectors.toMap(state -> name(state.destination()), state -> state.group().groupSize(), Integer::sum, TreeMap::new));
	}

	private String name(Race race) {
		return race.raceId().value();
	}

	private String name(Planet planet) {
		String id = "#" + planet.planetId().value();
		return owners.get(planet).map(owner -> "%s (%s)".formatted(id, name(owner))).orElse(id);
	}

	private void print(String event) {
		out.printf("  turn %d: %s%n", number, event);
	}
}
