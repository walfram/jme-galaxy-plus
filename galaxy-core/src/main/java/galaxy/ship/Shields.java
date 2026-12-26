package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import common.JsonNumber;

public record Shields(double size) implements ShipComponent {
	public Shields {
		size = new ValidAmount("Shields", size).value();
	}

	public Shields(JsonNode src) {
		this(new JsonNumber(src, "shields").amount());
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
