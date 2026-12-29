package galaxy.plus.saving;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import common.JsonNumber;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.JsonGameContext;
import galaxy.race.RaceId;

import java.util.List;

/**
 * A game with all that is needed to play on. In a file its format has a number, so that a later version can still read
 * old files, and an older one doesn't misread new ones.
 *
 * @param player the race of the person at the screen; the others are played automatically
 * @param races  all that started the game, also those that have left it since; their colours follow this order
 */
public record PlayedGame(GameContext game, RaceId player, List<RaceId> races) {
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
		this(game, player, game.races().playing().stream().map(Race::raceId).toList());
	}

	/**
	 * @throws RuntimeException of some kind if this isn't a saved game of a known format
	 */
	PlayedGame(JsonNode source) {
		this(
				new JsonGameContext(new KnownFormat(source).game()).parse(),
				new RaceId(source.required("player").asText()),
				new JsonChildren(source.required("races"), "races").items().map(race -> new RaceId(race.asText())).toList()
		);
	}

	void serializeTo(ObjectNode target) {
		target.put("format", FORMAT);
		target.put("player", player.value());
		ArrayNode list = target.putArray("races");
		races.forEach(race -> list.add(race.value()));
		game.serializeTo(target.putObject("game"));
	}

	public int turn() {
		return game.turn().number();
	}

	private record KnownFormat(JsonNode source) {

		JsonNode game() {
			int format = new JsonNumber(source, "format").whole();
			if (format != FORMAT) {
				throw new IllegalArgumentException("The saved game has format %d, but only %d is known".formatted(format, FORMAT));
			}
			return source.required("game");
		}
	}
}
