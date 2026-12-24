package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.planet.Coordinates;

/**
 * A square map that wraps around: a ship leaving at one edge appears at the opposite one, and
 * distances use the shorter way. Same rules as {@code ToroidalMapGeometry} in OpenGS, but with
 * (0, 0) in the middle of the map instead of in a corner.
 *
 * @param size length of each side
 */
public record GalaxyMap(double size) {

	public GalaxyMap {
		if (!(size > 0.0)) {
			throw new IllegalArgumentException("Map size must be positive, but got %s".formatted(size));
		}
	}

	public GalaxyMap(JsonNode src) {
		this(src.required("size").asDouble());
	}

	public double distance(Coordinates from, Coordinates to) {
		return Math.hypot(shorterWay(from.x(), to.x()), shorterWay(from.y(), to.y()));
	}

	/**
	 * The point reached by travelling the given distance from one point straight towards another.
	 */
	public Coordinates towards(Coordinates from, Coordinates to, double travelled) {
		double share = travelled / distance(from, to);

		return new Coordinates(
				wrapped(from.x() + shorterWay(from.x(), to.x()) * share),
				wrapped(from.y() + shorterWay(from.y(), to.y()) * share)
		);
	}

	private double shorterWay(double from, double to) {
		return wrapped(to - from);
	}

	/**
	 * The same place on the map, between minus half the size and half the size.
	 */
	private double wrapped(double value) {
		return Math.IEEEremainder(value, size);
	}

	public void serializeTo(ObjectNode target) {
		target.put("size", size);
	}
}
