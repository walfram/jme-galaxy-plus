package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import galaxy.GalaxyConstants;

public record CargoBay(double size) implements ShipComponent {

	public CargoBay(JsonNode src) {
		this(src.asDouble());
	}

	public CargoBay() {
		this(0.0);
	}

	@Override
	public double mass() {
		return size;
	}


	public double capacity() {
		return size + size * size / GalaxyConstants.CARGO_MAGIC;
	}

	public double capacity(TechLevel techLevel) {
		return techLevel.value() * capacity();
	}

}
