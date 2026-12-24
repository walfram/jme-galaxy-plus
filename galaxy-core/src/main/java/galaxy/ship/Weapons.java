package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

public record Weapons(int guns, double caliber) implements ShipComponent {
	public Weapons(JsonNode src) {
		this(
				src.get("guns").asInt(),
				src.get("caliber").asDouble()
		);
	}

	public Weapons() {
		this(0, 0.0);
	}

	@Override
	public double mass() {
		return caliber * (guns + 1) / 2.0;
	}

	public void serializeTo(ObjectNode target) {
		target.put("guns", guns);
		target.put("caliber", caliber);
	}
}
