package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.UUID;

public record ShipGroupId(String value) {

	public ShipGroupId() {
		this(UUID.randomUUID().toString());
	}

	public ShipGroupId(JsonNode src) {
		this(src.required("id").asText());
	}

	public void serializeTo(ObjectNode target) {
		target.put("id", value);
	}
}
