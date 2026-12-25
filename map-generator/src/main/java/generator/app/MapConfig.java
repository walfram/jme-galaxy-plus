package generator.app;

import common.Settings;
import galaxy.victory.RequiredShare;
import galaxy.victory.VictoryCondition;
import galaxy.victory.VictoryConditions;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Map generator settings. The bundled {@value #DEFAULTS} is always read first; a custom
 * file, if given, is laid over it, so it only needs the keys it changes.
 */
public final class MapConfig {
	static final String DEFAULTS = "conf.properties";

	private static final Pattern RACE_NAME = Pattern.compile("[\\p{L}\\p{N}_-]+");

	private final Settings settings;

	private MapConfig(Settings settings) {
		this.settings = settings;
	}

	/**
	 * Takes no arguments, or one: the path of a custom properties file.
	 */
	public static MapConfig fromArgs(String... args) {
		return switch (args.length) {
			case 0 -> load();
			case 1 -> load(Path.of(args[0]));
			default -> throw new IllegalArgumentException(
					"Expected at most one argument, the properties file, but got " + args.length);
		};
	}

	/**
	 * The bundled defaults alone.
	 */
	public static MapConfig load() {
		return new MapConfig(Settings.bundled(DEFAULTS));
	}

	/**
	 * @param customFile a file to lay over the defaults
	 */
	public static MapConfig load(Path customFile) {
		return new MapConfig(Settings.bundled(DEFAULTS).overlaidWith(Settings.file(customFile)));
	}

	public long seed() {
		String value = settings.required("seed");
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("seed must be a whole number, but is '" + value + "'");
		}
	}

	/**
	 * Width of the ASCII map in characters.
	 */
	public int mapWidth() {
		String value = settings.required("map.width");
		int width;
		try {
			width = Integer.parseInt(value);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("map.width must be a whole number, but is '" + value + "'");
		}
		if (width < 10) {
			throw new IllegalArgumentException("map.width must be at least 10, but is " + width);
		}
		return width;
	}

	/**
	 * The names of the races, one homeworld each.
	 */
	public List<String> races() {
		List<String> names = Arrays.stream(settings.required("races").split(","))
				.map(String::trim)
				.filter(name -> !name.isEmpty())
				.toList();
		if (names.isEmpty()) {
			throw new IllegalArgumentException("races must list at least one race");
		}

		Set<String> unique = new HashSet<>();
		for (String name : names) {
			if (!RACE_NAME.matcher(name).matches()) {
				throw new IllegalArgumentException("race name '" + name + "' may only contain letters, digits, '_' and '-'");
			}
			if (!unique.add(name)) {
				throw new IllegalArgumentException("race '" + name + "' is listed twice in races");
			}
		}
		return names;
	}

	/**
	 * How a new game is won.
	 */
	public VictoryCondition victory() {
		String share = settings.required("victory.share");
		try {
			return new VictoryConditions().named(settings.required("victory.winners"), new RequiredShare(Double.parseDouble(share)));
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("victory.share must be a number, but is '" + share + "'");
		}
	}

	/**
	 * Where to save the new game, or empty to save none.
	 */
	public Optional<GameFile> gameFile() {
		return settings.value("game.file").map(Path::of).map(GameFile::new);
	}

	/**
	 * Where the settings came from, in the order they were read.
	 */
	public List<String> sources() {
		return settings.sources();
	}
}
