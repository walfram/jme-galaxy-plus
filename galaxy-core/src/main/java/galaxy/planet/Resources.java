package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import common.JsonNumber;

public record Resources(double value) {
	public Resources {
		value = new ValidAmount("Resources", value).value();
	}

	public Resources(JsonNode src) {
		this(new JsonNumber(src, "resources").amount());
	}

	public void serializeTo(ObjectNode target) {
		target.put("resources", value);
	}
}
