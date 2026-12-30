package galaxy.plus.saving;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import common.JsonNumber;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.JsonGameContext;
import galaxy.plus.snapshot.report.TurnReport;
import galaxy.race.RaceId;

import java.util.List;

/**
 * A game with all that is needed to play on. In a file its format has a number, so that a later version can still read
 * old files, and an older one doesn't misread new ones.
 *
 * @param player the race of the person at the screen; the others are played automatically
 * @param races  all that started the game, also those that have left it since; their colours follow this order
 * @param report what happened in the last turn
 */
public record PlayedGame(GameContext game, RaceId player, List<RaceId> races, TurnReport report) {
	private static final int FORMAT = 1;

	/**
	 * @throws IllegalArgumentException if the player's race never was in the game
	 */
	public PlayedGame {
		races = List.copyOf(races);
		if (!races.contains(player)) {
			throw new IllegalArgumentException("The player's race %s isn't among the races %s".formatted(player, races));
		}
	}

	/**
	 * @param game one that no race has left yet
	 */
	public PlayedGame(GameContext game, RaceId player) {
		this(game, player, game.races().playing().stream().map(Race::raceId).toList(), new TurnReport(game.turn().number()));
	}

	/**
	 * @throws NewerFormat      if a later version saved it
	 * @throws RuntimeException of some other kind if this isn't a saved game
	 */
	PlayedGame(JsonNode source) {
		this(new JsonGameContext(new KnownFormat(source).game()).parse(), source);
	}

	/**
	 * Games saved before there were reports go on without one.
	 */
	private PlayedGame(GameContext game, JsonNode source) {
		this(
				game,
				new RaceId(source.required("player").asText()),
				new JsonChildren(source.required("races"), "races").items().map(race -> new RaceId(race.asText())).toList(),
				source.has("report") ? new TurnReport(source.required("report")) : new TurnReport(game.turn().number())
		);
	}

	void serializeTo(ObjectNode target) {
		target.put("format", FORMAT);
		target.put("player", player.value());
		ArrayNode list = target.putArray("races");
		races.forEach(race -> list.add(race.value()));
		report.serializeTo(target.putObject("report"));
		game.serializeTo(target.putObject("game"));
	}

	/**
	 * The same game, after a turn in which this happened.
	 */
	public PlayedGame with(TurnReport next) {
		return new PlayedGame(game, player, races, next);
	}

	public int turn() {
		return game.turn().number();
	}

	private record KnownFormat(JsonNode source) {

		JsonNode game() {
			int format = new JsonNumber(source, "format").whole();
			if (format > FORMAT) {
				throw new NewerFormat(format, FORMAT);
			}
			if (format != FORMAT) {
				throw new IllegalArgumentException("The saved game has format %d, but only %d is known".formatted(format, FORMAT));
			}
			return source.required("game");
		}
	}
}
