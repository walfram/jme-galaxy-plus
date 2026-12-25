package generator;

import galaxy.victory.VictoryCondition;
import generator.app.AsciiMap;
import generator.app.GameFile;
import generator.app.MapConfig;
import generator.app.MapStatistics;
import generator.classic.ClassicGeneratedPlanets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.util.List;
import java.util.Optional;

/**
 * Generates a map and logs it. Saves a new game on this map if {@code game.file} is set.
 * <p>
 * Settings come from the bundled {@code conf.properties}; pass the path of another
 * properties file to lay its values over them:
 * {@code ./gradlew :map-generator:run --args="my-galaxy.properties"}
 */
public final class MapGeneratorApp {
	private static final Logger log = LoggerFactory.getLogger(MapGeneratorApp.class);

	private static final int PLANET_RATIO = 10;

	private MapGeneratorApp() {
	}

	public static void main(String[] args) {
		MapConfig config;
		long seed;
		int mapWidth;
		List<String> races;
		VictoryCondition victory;
		Optional<GameFile> gameFile;
		try {
			config = MapConfig.fromArgs(args);
			seed = config.seed();
			mapWidth = config.mapWidth();
			races = config.races();
			victory = config.victory();
			gameFile = config.gameFile();
		} catch (IllegalArgumentException e) {
			log.error(e.getMessage());
			log.error("Usage: map-generator [properties-file]");
			System.exit(1);
			return;
		}

		log.info("Config: {}", String.join(", then ", config.sources()));

		GeneratedPlanets map = new ClassicGeneratedPlanets(races.size(), PLANET_RATIO, seed);
		for (String line : new AsciiMap(map, mapWidth).lines()) {
			log.info(line);
		}
		log.info("");
		for (String line : new MapStatistics(seed, map).lines()) {
			log.info(line);
		}

		gameFile.ifPresent(file -> {
			try {
				file.create(new NewGame(races, map, victory).start());
			} catch (FileAlreadyExistsException e) {
				log.error("There is already a file {}; choose another game.file, or remove it first", file);
				System.exit(1);
			} catch (IOException e) {
				log.error("Cannot save the game to {}: {}", file, e.getMessage());
				System.exit(1);
			}
			log.info("");
			log.info("New game saved to {}", file);
		});
	}
}
