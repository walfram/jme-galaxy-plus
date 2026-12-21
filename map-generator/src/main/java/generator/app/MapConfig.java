package generator.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Map generator settings. The bundled {@value #DEFAULTS} is always read first; a custom
 * file, if given, is laid over it, so it only needs the keys it changes.
 */
public final class MapConfig {
	static final String DEFAULTS = "conf.properties";

	private final Properties properties;
	private final List<String> sources;

	private MapConfig(Properties properties, List<String> sources) {
		this.properties = properties;
		this.sources = List.copyOf(sources);
	}

	/**
	 * Takes no arguments, or one: the path of a custom properties file.
	 */
	public static MapConfig fromArgs(String... args) {
		return switch (args.length) {
			case 0 -> load(null);
			case 1 -> load(Path.of(args[0]));
			default -> throw new IllegalArgumentException(
					"Expected at most one argument, the properties file, but got " + args.length);
		};
	}

	/**
	 * @param customFile a file to lay over the defaults, or {@code null} for the defaults alone
	 */
	public static MapConfig load(Path customFile) {
		Properties properties = new Properties();
		List<String> sources = new ArrayList<>();

		try (InputStream defaults = MapConfig.class.getClassLoader().getResourceAsStream(DEFAULTS)) {
			if (defaults == null) {
				throw new IllegalStateException("Bundled " + DEFAULTS + " is missing from the classpath");
			}
			properties.load(new InputStreamReader(defaults, StandardCharsets.UTF_8));
			sources.add(DEFAULTS + " (built-in)");
		} catch (IOException e) {
			throw new IllegalStateException("Cannot read bundled " + DEFAULTS, e);
		}

		if (customFile != null) {
			Path file = customFile.toAbsolutePath().normalize();
			if (!Files.isRegularFile(file)) {
				throw new IllegalArgumentException("Properties file not found: " + file);
			}
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				properties.load(reader);
			} catch (IOException e) {
				throw new IllegalArgumentException("Cannot read properties file " + file, e);
			}
			sources.add(file.toString());
		}

		return new MapConfig(properties, sources);
	}

	public long seed() {
		String value = required("seed");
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
		String value = required("map.width");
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
	 * Where the settings came from, in the order they were read.
	 */
	public List<String> sources() {
		return sources;
	}

	private String required(String key) {
		String value = properties.getProperty(key);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(key + " is not set");
		}
		return value.trim();
	}
}
