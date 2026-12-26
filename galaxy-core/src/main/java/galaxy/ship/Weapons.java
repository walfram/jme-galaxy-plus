package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import common.JsonNumber;

public record Weapons(int guns, double caliber) implements ShipComponent {
	public Weapons {
		guns = (int) new ValidAmount("Guns", guns).value();
		caliber = new ValidAmount("Caliber", caliber).value();
	}

	public Weapons(JsonNode src) {
		this(
				new JsonNumber(src, "guns").whole(),
				new JsonNumber(src, "caliber").amount()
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
