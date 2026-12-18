package hex.grid;

import com.jme3.math.Vector3f;
import jme3utilities.math.noise.Generator;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.*;

public class HexGridTest {

	private final HexGrid hexGrid = new HexGrid(10.0);

	@Test
	void should_return_12_cells_for_ring_2() {
		HexCell origin = hexGrid.cell(0, 0);

		Collection<HexCell> ring1 = origin.neighbourRing(1);
		assertEquals(6, ring1.size());

		Collection<HexCell> ring2 = origin.neighbourRing(2);
		assertEquals(12, ring2.size());
	}

	@Test
	void should_return_cell_neighbours() {
		HexCell cell = new HexCell(1, 2, 10.0);

		Collection<HexCell> neighbours = cell.neighbours();
		assertEquals(6, neighbours.size());
	}

	@Test
	void should_check_if_point_is_inside_cell() {
		HexCell cell = new HexCell(0, 2, 10.0);

		assertTrue(cell.contains(new Vector3f(15.0f, 25f, 0.0f)));
		assertFalse(cell.contains(new Vector3f(5f, 25f, 0.0f)));
	}

	@Test
	void should_return_hex_cell_center() {
		HexCell cell = new HexCell(0, 2, 10.0);
		assertEquals(new Vector3f(17.320509f, 30.0f, 0.0f), cell.center());
	}

	@Test
	void should_convert_2d_to_hex_grid() {
		HexCell cell = hexGrid.toCell(15.0, 25.0);
		assertEquals(new HexCell(0, 2, 10.0),  cell);
	}

	@Test
	void should_pick_random_points_inside_cell() {
		Generator generator = new Generator(1337);
		HexCell[] cells = {hexGrid.cell(0, 0), hexGrid.cell(3, -2), hexGrid.cell(-7, 12)};

		for (HexCell cell : cells) {
			for (int i = 0; i < 10_000; i++) {
				Vector2d point = cell.randomPoint(generator);
				assertEquals(cell, hexGrid.toCell(point.x(), point.y()));
			}
		}
	}

	@Test
	void should_spread_random_points_evenly_over_cell() {
		Generator generator = new Generator(1337);
		HexCell cell = hexGrid.cell(3, -2);
		Vector3f center = cell.center();

		int count = 60_000;
		int[] sectors = new int[6];
		int inner = 0;
		for (int i = 0; i < count; i++) {
			Vector2d point = cell.randomPoint(generator);
			double angle = Math.atan2(point.y() - center.y, point.x() - center.x) + Math.PI;
			sectors[Math.min(5, (int) (angle / (Math.PI / 3.0)))]++;

			Vector2d scaled = new Vector2d((point.x() - center.x) * 2.0, (point.y() - center.y) * 2.0);
			if (hexGrid.toCell(scaled.x(), scaled.y()).equals(hexGrid.cell(0, 0))) inner++;
		}

		for (int sector : sectors) {
			assertEquals(count / 6.0, sector, count * 0.01);
		}
		// a hexagon half the size has a quarter of the area
		assertEquals(count / 4.0, inner, count * 0.01);
	}

}
