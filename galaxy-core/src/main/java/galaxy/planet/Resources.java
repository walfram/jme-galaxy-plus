package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Resources(double value) {
	public Resources(JsonNode src) {
		this(src.required("resources").asDouble());
	}

	public void serializeTo(ObjectNode target) {
		target.put("resources", value);
	}
}
