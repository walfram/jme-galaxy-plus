package common;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Map;
import java.util.stream.Stream;

/**
 * What a JSON list or object contains. Jackson itself quietly treats anything else, such as a text, as empty.
 * A missing node is empty here too, because older saved games lack some of them.
 */
public final class JsonChildren {
	private final JsonNode node;
	private final String name;

	/**
	 * @param name what the node is called, for the error message
	 */
	public JsonChildren(JsonNode node, String name) {
		this.node = node;
		this.name = name;
	}

	/**
	 * @throws IllegalArgumentException if it isn't a list
	 */
	public Stream<JsonNode> items() {
		require(node.isArray(), "a list");
		return node.valueStream();
	}

	/**
	 * @throws IllegalArgumentException if it isn't an object
	 */
	public Stream<Map.Entry<String, JsonNode>> fields() {
		require(node.isObject(), "an object");
		return node.propertyStream();
	}

	private void require(boolean fits, String expected) {
		if (!fits && !node.isMissingNode()) {
			throw new IllegalArgumentException("%s must be %s, but is %s".formatted(name, expected, node));
		}
	}
}
