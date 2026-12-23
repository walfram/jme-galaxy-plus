package common;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Text settings by key, read from properties files, and the names of the files they came from.
 * <p>
 * Usually an app's bundled defaults with the user's file on top, which then only needs the keys it
 * changes: {@code Settings.bundled("app.properties").overlaidWith(Settings.file(path))}.
 */
public final class Settings {
	private final Map<String, String> values;
	private final List<String> sources;

	public Settings(Map<String, String> values, List<String> sources) {
		this.values = Map.copyOf(values);
		this.sources = List.copyOf(sources);
	}

	private Settings(Properties properties, String source) {
		this(
				properties.stringPropertyNames().stream().collect(Collectors.toMap(key -> key, properties::getProperty)),
				List.of(source)
		);
	}

	/**
	 * Reads a properties file from the classpath.
	 */
	public static Settings bundled(String name) {
		try (InputStream input = Settings.class.getClassLoader().getResourceAsStream(name)) {
			if (input == null) {
				throw new IllegalStateException("Bundled " + name + " is missing from the classpath");
			}
			Properties properties = new Properties();
			properties.load(new InputStreamReader(input, StandardCharsets.UTF_8));
			return new Settings(properties, name + " (built-in)");
		} catch (IOException e) {
			throw new IllegalStateException("Cannot read bundled " + name, e);
		}
	}

	/**
	 * Reads the user's own properties file.
	 */
	public static Settings file(Path path) {
		Path file = path.toAbsolutePath().normalize();
		if (!Files.isRegularFile(file)) {
			throw new IllegalArgumentException("Properties file not found: " + file);
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			Properties properties = new Properties();
			properties.load(reader);
			return new Settings(properties, file.toString());
		} catch (IOException e) {
			throw new IllegalArgumentException("Cannot read properties file " + file, e);
		}
	}

	/**
	 * These settings with the other ones on top: where both have a key, the other's value counts.
	 */
	public Settings overlaidWith(Settings other) {
		Map<String, String> merged = new HashMap<>(values);
		merged.putAll(other.values);
		return new Settings(merged, Stream.concat(sources.stream(), other.sources.stream()).toList());
	}

	/**
	 * These settings without the keys that start with {@code prefix}.
	 */
	public Settings without(String prefix) {
		return new Settings(
				values.entrySet().stream()
						.filter(entry -> !entry.getKey().startsWith(prefix))
						.collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)),
				sources
		);
	}

	public Set<String> keys() {
		return values.keySet();
	}

	/**
	 * The value without surrounding spaces, or empty if the key is missing or its value is blank.
	 */
	public Optional<String> value(String key) {
		return Optional.ofNullable(values.get(key)).map(String::trim).filter(value -> !value.isEmpty());
	}

	/**
	 * The value without surrounding spaces, which must be there.
	 */
	public String required(String key) {
		return value(key).orElseThrow(() -> new IllegalArgumentException(key + " is not set"));
	}

	/**
	 * Where the settings came from, in the order they were read.
	 */
	public List<String> sources() {
		return sources;
	}
}
