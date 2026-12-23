package generator.classic;

import hex.grid.Vector2d;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Where planets have been placed so far, whatever their type.
 */
final class OccupiedPoints {
	private final List<Vector2d> points;

	OccupiedPoints(Collection<Vector2d> points) {
		this.points = new ArrayList<>(points);
	}

	void add(Vector2d point) {
		points.add(point);
	}

	/**
	 * Whether {@code point} is at least {@code minDistance} away from every occupied one.
	 */
	boolean hasRoomAt(Vector2d point, double minDistance) {
		return points.stream()
				.noneMatch(other -> Math.hypot(point.x() - other.x(), point.y() - other.y()) < minDistance);
	}
}
