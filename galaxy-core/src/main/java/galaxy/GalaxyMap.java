package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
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
		if (!(size > 0.0) || Double.isInfinite(size)) {
			throw new IllegalArgumentException("Map size must be positive, but got %s".formatted(size));
		}
	}

	public GalaxyMap(JsonNode src) {
		this(new JsonNumber(src, "size").value());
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

	/**
	 * Where a place is as seen from another: a straight line there is the shorter way. The point is beyond the edge
	 * of the map if that way leads over it.
	 */
	public Coordinates seenFrom(Coordinates viewer, Coordinates place) {
		return new Coordinates(viewer.x() + shorterWay(viewer.x(), place.x()), viewer.y() + shorterWay(viewer.y(), place.y()));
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
