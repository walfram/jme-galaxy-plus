package galaxy.fullgame;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.context.GameContext;
import galaxy.context.JsonGameContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A game as it is written to a file.
 */
final class SavedGame {
	private final JsonNode json;

	SavedGame(GameContext game) {
		ObjectNode target = new ObjectMapper().createObjectNode();
		game.serializeTo(target);
		this.json = target;
	}

	GameContext load() {
		return new JsonGameContext(json).parse();
	}

	/**
	 * Compares everything but the IDs of ship groups, which are random for new groups.
	 */
	void requireSameAs(SavedGame other) {
		assertEquals(withoutGroupIds(), other.withoutGroupIds(), "The loaded copy went on differently");
	}

	/**
	 * Compares everything.
	 */
	void requireUnchanged(GameContext game, String reason) {
		assertEquals(json, new SavedGame(game).json, reason);
	}

	private JsonNode withoutGroupIds() {
		JsonNode copy = json.deepCopy();
		copy.path("entities").path("shipGroups").forEach(group -> ((ObjectNode) group).remove("id"));
		return copy;
	}
}
