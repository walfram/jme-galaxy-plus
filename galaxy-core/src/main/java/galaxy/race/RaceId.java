package galaxy.race;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record RaceId(String value) {
	public RaceId(JsonNode src) {
		this(src.required("raceId").asText());
	}

	public void serializeTo(ObjectNode target) {
		target.put("raceId", value);
	}
}
