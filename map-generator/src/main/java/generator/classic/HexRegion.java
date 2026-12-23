package generator.classic;

import hex.grid.HexCell;
import hex.grid.Vector2d;
import jme3utilities.math.noise.Generator;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The part of the map where planets are placed: the given cells and their neighbours.
 * Grows by a ring of cells when there is no room left.
 */
final class HexRegion {
	private static final int MAX_ATTEMPTS = 1024;

	private List<HexCell> cells;

	HexRegion(Collection<HexCell> centers) {
		this.cells = withNeighbours(centers);
	}

	/**
	 * Returns a random point that is at least {@code minDistance} away from all {@code occupied} points.
	 */
	Vector2d freePoint(OccupiedPoints occupied, double minDistance, Generator generator) {
		while (true) {
			for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
				Vector2d point = cells.get(generator.nextInt(cells.size())).randomPoint(generator);
				if (occupied.hasRoomAt(point, minDistance)) {
					return point;
				}
			}

			cells = withNeighbours(cells);
		}
	}

	int size() {
		return cells.size();
	}

	private List<HexCell> withNeighbours(Collection<HexCell> cells) {
		Set<HexCell> result = new LinkedHashSet<>(cells);
		for (HexCell cell : cells) {
			result.addAll(cell.neighbours());
		}
		return new ArrayList<>(result);
	}
}
