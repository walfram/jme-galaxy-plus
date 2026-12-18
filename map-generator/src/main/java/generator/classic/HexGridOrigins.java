package generator.classic;

import hex.grid.HexCell;
import hex.grid.HexGrid;
import jme3utilities.math.noise.Generator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Picks one cell per race so that no two picked cells touch. Any points inside two
 * different picked cells are at least {@code minDistance} apart.
 */
public class HexGridOrigins {
	private final int raceCount;
	private final HexGrid grid;

	public HexGridOrigins(int raceCount, double minDistance) {
		this.raceCount = raceCount;
		// the shortest gap between cells that don't touch is one cell edge, which equals the radius
		this.grid = new HexGrid(minDistance);
	}

	public List<HexCell> cells(Generator generator) {
		List<HexCell> result = new ArrayList<>(raceCount);

		Set<HexCell> candidates = new HashSet<>();
		Set<HexCell> occupied = new HashSet<>();

		HexCell origin = grid.cell(0, 0);
		result.add(origin);

		occupied.add(origin);
		occupied.addAll(origin.neighbours());

		candidates.addAll(origin.neighbourRing(2));

		while (result.size() < raceCount) {
			long skip = generator.nextLong(candidates.size());
			HexCell cell = candidates.stream().skip(skip).findFirst().orElseThrow();
			result.add(cell);

			occupied.add(cell);
			occupied.addAll(cell.neighbours());

			candidates.addAll(cell.neighbourRing(2));
			candidates.removeAll(occupied);
		}

		return result;
	}
}
