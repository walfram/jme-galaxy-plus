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

	/**
	 * Rounded to two decimals, half to even, as in OpenGS's {@code ShipGroup.getShipCapacity}.
	 */
	public double capacity(TechLevel techLevel) {
		return Math.rint(techLevel.value() * capacity() * 100.0) / 100.0;
	}

}
