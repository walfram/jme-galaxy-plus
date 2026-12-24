package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Size(double value) {
	public Size(JsonNode src) {
		this(src.required("size").asDouble());
	}

	public void serializeTo(ObjectNode target) {
		target.put("size", value);
	}
}
