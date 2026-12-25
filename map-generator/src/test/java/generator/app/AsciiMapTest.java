package generator.app;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import generator.GeneratedPlanets;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AsciiMapTest {

	private static final int WIDTH = 100;

	@Test
	void should_draw_framed_grid_of_given_width() {
		List<String> lines = new AsciiMap(new ClassicGeneratedPlanets(10, 10, 1337), WIDTH).lines();
		List<String> grid = grid(lines);

		assertEquals("+" + "-".repeat(WIDTH) + "+", lines.getFirst());
		for (String row : grid) {
			assertEquals(WIDTH + 2, row.length());
			assertTrue(row.startsWith("|") && row.endsWith("|"));
		}
	}

	@Test
	void should_mark_every_homeworld_once() {
		String grid = String.join("\n", grid(new AsciiMap(new ClassicGeneratedPlanets(10, 10, 1337), WIDTH).lines()));

		// homeworlds are at least 30 units apart, so they never share a character
		for (char letter = 'A'; letter <= 'J'; letter++) {
			assertEquals(1, count(grid, letter), "race " + letter);
		}
		assertEquals(0, count(grid, 'K'));
	}

	@Test
	void should_put_north_up_and_east_right() {
		Planet west = planet(0, 0, 100);
		Planet north = planet(10, 10, 100);
		Planet east = planet(20, 0, 100);
		GeneratedPlanets map = map(List.of(west, north, east), List.of());

		List<String> grid = grid(new AsciiMap(map, 21).lines());

		assertEquals("|          *          |", grid.getFirst());
		assertEquals("|*                   *|", grid.getLast());
	}

	@Test
	void should_draw_more_important_planet_when_two_share_a_character() {
		Planet asteroid = planet(0, 0, 1);
		Planet giant = planet(0.01, 0, 1500);
		Planet far = planet(100, 100, 1);
		GeneratedPlanets map = map(List.of(asteroid, giant, far), List.of());

		List<String> grid = grid(new AsciiMap(map, 10).lines());

		assertEquals('&', grid.getLast().charAt(1));
	}

	@Test
	void should_mark_daughters_with_lower_case_race_letter() {
		Planet home = planet(0, 0, 1000);
		Planet daughter = planet(100, 0, 500);
		Planet other = planet(50, 50, 600);
		GeneratedPlanets map = map(List.of(home, daughter, other), List.of(List.of(home, daughter)));

		List<String> grid = grid(new AsciiMap(map, 11).lines());

		assertEquals("|     +     |", grid.getFirst());
		assertEquals("|A         a|", grid.getLast());
	}

	private static long count(String text, char symbol) {
		return text.chars().filter(c -> c == symbol).count();
	}

	private static List<String> grid(List<String> lines) {
		return lines.stream().filter(line -> line.startsWith("|")).toList();
	}

	private static Planet planet(double x, double y, double size) {
		return new Planet(new Coordinates(x, y), new Size(size), new Resources(1.0));
	}

	private static GeneratedPlanets map(List<Planet> planets, List<List<Planet>> homeworlds) {
		return new GeneratedPlanets() {
			@Override
			public GalaxyMap map() {
				return new GalaxyMap(1000.0);
			}

			@Override
			public List<Planet> allPlanets() {
				return planets;
			}

			@Override
			public List<List<Planet>> homeworlds() {
				return homeworlds;
			}
		};
	}
}
