package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
import galaxy.GalaxyConstants;

public record Coordinates(double x, double y) {
	public Coordinates {
		if (!Double.isFinite(x) || !Double.isFinite(y)) {
			throw new IllegalArgumentException("Coordinates must be numbers, but are %s and %s".formatted(x, y));
		}
	}

	public Coordinates(JsonNode src) {
		this(
				new JsonNumber(src, "x").value(),
				new JsonNumber(src, "y").value()
		);
	}

	/**
	 * Whether both are the same point but for rounding errors.
	 */
	public boolean isNear(Coordinates other) {
		return Math.hypot(x - other.x, y - other.y) < GalaxyConstants.ROUNDING_TOLERANCE;
	}

	public void serializeTo(ObjectNode target) {
		target.put("x", x);
		target.put("y", y);
	}
}
