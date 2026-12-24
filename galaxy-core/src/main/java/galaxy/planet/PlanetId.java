package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.UUID;

public record PlanetId(String value) {
	public PlanetId() {
		this(UUID.randomUUID().toString());
	}

	public PlanetId(JsonNode src) {
		this(src.required("planetId").asText());
	}

	public void serializeTo(ObjectNode target) {
		target.put("planetId", value);
	}
}
