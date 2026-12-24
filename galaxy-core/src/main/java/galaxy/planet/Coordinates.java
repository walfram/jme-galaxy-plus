package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Coordinates(double x, double y) {
	public Coordinates(JsonNode src) {
		this(
				src.get("x").asDouble(),
				src.get("y").asDouble()
		);
	}

	public void serializeTo(ObjectNode target) {
		target.put("x", x);
		target.put("y", y);
	}
}
