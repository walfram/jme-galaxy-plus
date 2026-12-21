package generator;

import generator.app.AsciiMap;
import generator.app.MapConfig;
import generator.app.MapStatistics;
import generator.classic.ClassicGeneratedPlanets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Generates a map and logs it.
 * <p>
 * Settings come from the bundled {@code conf.properties}; pass the path of another
 * properties file to lay its values over them:
 * {@code ./gradlew :map-generator:run --args="my-galaxy.properties"}
 */
public final class MapGeneratorApp {
	private static final Logger log = LoggerFactory.getLogger(MapGeneratorApp.class);

	private static final int RACE_COUNT = 10;
	private static final int PLANET_RATIO = 10;

	private MapGeneratorApp() {
	}

	public static void main(String[] args) {
		MapConfig config;
		long seed;
		int mapWidth;
		try {
			config = MapConfig.fromArgs(args);
			seed = config.seed();
			mapWidth = config.mapWidth();
		} catch (IllegalArgumentException e) {
			log.error(e.getMessage());
			log.error("Usage: map-generator [properties-file]");
			System.exit(1);
			return;
		}

		log.info("Config: {}", String.join(", then ", config.sources()));

		GeneratedPlanets map = new ClassicGeneratedPlanets(RACE_COUNT, PLANET_RATIO, seed);
		for (String line : new AsciiMap(map, mapWidth).lines()) {
			log.info(line);
		}
		log.info("");
		for (String line : new MapStatistics(seed, map).lines()) {
			log.info(line);
		}
	}
}
