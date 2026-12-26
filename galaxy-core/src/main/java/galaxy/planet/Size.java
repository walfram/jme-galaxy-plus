package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import common.JsonNumber;

public record Size(double value) {
	public Size {
		value = new ValidAmount("Planet size", value).value();
	}

	public Size(JsonNode src) {
		this(new JsonNumber(src, "size").amount());
	}

	public void serializeTo(ObjectNode target) {
		target.put("size", value);
	}
}
