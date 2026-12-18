package generator.classic;

import hex.grid.HexCell;
import hex.grid.Vector2d;
import jme3utilities.math.noise.Generator;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class HexRegionTest {

	@Test
	void should_grow_when_there_is_no_room() {
		Generator generator = new Generator(1337);
		HexRegion region = new HexRegion(List.of(new HexCell(0, 0, 10.0)));
		assertEquals(7, region.size());

		List<Vector2d> occupied = new ArrayList<>();
		for (int i = 0; i < 30; i++) {
			Vector2d point = region.freePoint(occupied, 20.0, generator);
			assertTrue(HexRegion.isFree(point, occupied, 20.0));
			occupied.add(point);
		}

		assertTrue(region.size() > 7);
	}
}
