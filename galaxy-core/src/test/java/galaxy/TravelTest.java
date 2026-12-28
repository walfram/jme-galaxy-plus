package galaxy;

import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.state.InHyperspace;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TravelTest {
	private final GalaxyMap map = new GalaxyMap(400.0);

	@Test
	void should_count_turns() {
		Coordinates home = new Coordinates(0, 0);

		assertEquals(1, new Travel(map, 20.0).turns(home, home));
		assertEquals(1, new Travel(map, 20.0).turns(home, new Coordinates(20, 0)));
		assertEquals(2, new Travel(map, 20.0).turns(home, new Coordinates(20.1, 0)));
		assertEquals(1, new Travel(map, 20.0).turns(new Coordinates(195, 0), new Coordinates(-195, 0)), "over the edge");
	}

	@Test
	void should_see_places_over_the_edge() {
		assertEquals(new Coordinates(205, 10), map.seenFrom(new Coordinates(195, 10), new Coordinates(-195, 10)));
		assertEquals(new Coordinates(-195, 10), map.seenFrom(new Coordinates(-190, 10), new Coordinates(-195, 10)));
	}

	@Test
	void should_need_a_speed() {
		assertThrows(IllegalArgumentException.class, () -> new Travel(map, 0.0));
		assertThrows(IllegalArgumentException.class, () -> new Travel(map, Double.NaN));
	}

	@Test
	void should_agree_with_ships_that_really_travel() {
		Random random = new Random(1);
		for (int i = 0; i < 2000; i++) {
			Planet from = planet(random);
			Planet to = planet(random);
			double speed = 5.0 + random.nextInt(60);
			InHyperspace state = new InHyperspace(new ShipGroup(new Race("Red"), Fixtures.drone()), from, to, from.coordinates());
			int turns = 1;
			while (!state.arrivesThisTurn(map, speed)) {
				state = state.moved(map, speed);
				turns++;
			}
			assertEquals(turns, new Travel(map, speed).turns(from.coordinates(), to.coordinates()));
		}
	}

	private Planet planet(Random random) {
		return new Planet(new Coordinates(random.nextInt(400) - 200, random.nextInt(400) - 200), new Size(100), new Resources(1));
	}
}
