package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Engines(double size) implements ShipComponent {

	public Engines(JsonNode src) {
		this(src.required("engines").asDouble());
	}

	public Engines() {
		this(0.0);
	}

	@Override
	public double mass() {
		return size;
	}

	public void serializeTo(ObjectNode target) {
		target.put("engines", size);
	}
}
