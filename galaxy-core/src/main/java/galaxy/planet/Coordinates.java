package galaxy.planet;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;

public record Coordinates(double x, double y) {
	public Coordinates(JsonNode src) {
		this(
				src.get("x").asDouble(),
				src.get("y").asDouble()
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
