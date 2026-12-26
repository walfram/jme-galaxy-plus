package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import common.JsonNumber;

public record Engines(double size) implements ShipComponent {
	public Engines {
		size = new ValidAmount("Engines", size).value();
	}

	public Engines(JsonNode src) {
		this(new JsonNumber(src, "engines").amount());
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
