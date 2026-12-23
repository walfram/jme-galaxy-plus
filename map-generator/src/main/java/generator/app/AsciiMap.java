package generator.app;

import galaxy.Planet;
import generator.GeneratedPlanets;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Draws planet positions on a character grid, north (+y) up.
 * <p>
 * Homeworlds are capital letters, one per race ({@code A} is race 1), and their daughter
 * worlds the same letter in lower case. Other planets show their size with a symbol that
 * is never a letter. When two planets fall on the same character, the more important one
 * is drawn.
 */
public final class AsciiMap {
	// a terminal character is about twice as tall as it is wide
	private static final double CHAR_ASPECT = 2.0;

	private static final Mark EMPTY = new Mark(' ', 0);

	private final GeneratedPlanets map;
	private final int width;

	public AsciiMap(GeneratedPlanets map, int width) {
		if (width < 2) {
			throw new IllegalArgumentException("width must be at least 2, but is " + width);
		}
		this.map = map;
		this.width = width;
	}

	public List<String> lines() {
		List<Planet> planets = map.allPlanets();
		Map<Planet, Mark> marks = marks();

		double minX = Double.MAX_VALUE, maxX = -Double.MAX_VALUE;
		double minY = Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		for (Planet planet : planets) {
			minX = Math.min(minX, planet.coordinates().x());
			maxX = Math.max(maxX, planet.coordinates().x());
			minY = Math.min(minY, planet.coordinates().y());
			maxY = Math.max(maxY, planet.coordinates().y());
		}
		double spanX = Math.max(maxX - minX, 1e-9);
		double spanY = Math.max(maxY - minY, 1e-9);
		int height = Math.max(2, (int) Math.round(width * spanY / spanX / CHAR_ASPECT));

		Mark[][] grid = new Mark[height][width];
		for (Mark[] row : grid) {
			Arrays.fill(row, EMPTY);
		}

		for (Planet planet : planets) {
			int col = (int) Math.round((planet.coordinates().x() - minX) / spanX * (width - 1));
			int row = (int) Math.round((maxY - planet.coordinates().y()) / spanY * (height - 1));
			Mark mark = marks.get(planet);
			if (mark.rank() > grid[row][col].rank()) {
				grid[row][col] = mark;
			}
		}

		List<String> lines = new ArrayList<>(height + 6);
		String border = "+" + "-".repeat(width) + "+";
		lines.add(border);
		for (Mark[] row : grid) {
			StringBuilder line = new StringBuilder(width + 2).append('|');
			for (Mark mark : row) {
				line.append(mark.symbol());
			}
			lines.add(line.append('|').toString());
		}
		lines.add(border);
		lines.add("One character is about %.1f x %.1f units.".formatted(spanX / (width - 1), spanY / (height - 1)));
		lines.add("A-Z homeworld of race 1-26, a-z its daughter worlds (races 27+: H and h)");
		lines.add(Arrays.stream(PlanetKind.values())
				.filter(kind -> kind != PlanetKind.HOMEWORLD && kind != PlanetKind.DAUGHTER)
				.map(kind -> kind.symbol() + " " + kind.label())
				.collect(Collectors.joining(", ")));
		return lines;
	}

	private Map<Planet, Mark> marks() {
		Map<Planet, Mark> marks = new HashMap<>();
		new PlanetKinds(map).byPlanet().forEach((planet, kind) -> marks.put(planet, new Mark(kind.symbol(), rank(kind))));

		List<List<Planet>> homeworlds = map.homeworlds();
		for (int race = 0; race < homeworlds.size(); race++) {
			List<Planet> worlds = homeworlds.get(race);
			char letter = race < 26 ? (char) ('A' + race) : 'H';
			marks.put(worlds.getFirst(), new Mark(letter, rank(PlanetKind.HOMEWORLD)));
			for (Planet daughter : worlds.subList(1, worlds.size())) {
				marks.put(daughter, new Mark(Character.toLowerCase(letter), rank(PlanetKind.DAUGHTER)));
			}
		}
		return marks;
	}

	// kinds are listed from most to least important
	private int rank(PlanetKind kind) {
		return PlanetKind.values().length - kind.ordinal();
	}

	private record Mark(char symbol, int rank) {
	}
}
