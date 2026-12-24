package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Shields(double size) implements ShipComponent {
	public Shields(JsonNode src) {
		this(src.required("shields").asDouble());
	}

	public Shields() {
		this(0.0);
	}

	@Override
	public double mass() {
		return size;
	}

	public void serializeTo(ObjectNode target) {
		target.put("shields", size);
	}
}
