package galaxy.battle.app;

import galaxy.battle.fleet.FleetKind;
import galaxy.battle.fleet.FleetKinds;
import galaxy.battle.report.ProtocolLevel;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Battle simulator settings. The bundled {@value #DEFAULTS} is always read first; a custom file,
 * if given, is laid over it, so it only needs the keys it changes.
 * <p>
 * Every value is read and checked when the config is loaded, so a mistake is reported before any
 * battle is fought.
 */
public final class BattleConfig {
	static final String DEFAULTS = "battle.properties";

	/** A race name has to work as part of a properties key such as {@code race.Red.fleet}. */
	private static final Pattern RACE_NAME = Pattern.compile("[\\p{L}\\p{N}_-]+");

	private final List<String> sources;
	private final long seed;
	private final List<String> races;
	private final Map<String, FleetKind> fleets;
	private final Map<String, List<String>> peace;
	private final ProtocolLevel protocol;
	private final Path reportFile;

	private BattleConfig(Properties properties, List<String> sources) {
		this.sources = List.copyOf(sources);
		this.seed = parseSeed(required(properties, "seed"));
		this.races = parseRaces(required(properties, "races"));
		this.fleets = parseFleets(properties, races);
		this.peace = parsePeace(properties, races);
		this.protocol = parseProtocol(required(properties, "protocol"));
		String file = properties.getProperty("report.file", "").trim();
		this.reportFile = file.isEmpty() ? null : Path.of(file);
		checkRaceKeys(properties, races);
	}

	/**
	 * Takes no arguments, or one: the path of a custom properties file.
	 */
	public static BattleConfig fromArgs(String... args) {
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
	public static BattleConfig load(Path customFile) {
		Properties properties = new Properties();
		List<String> sources = new ArrayList<>();

		try (InputStream defaults = BattleConfig.class.getClassLoader().getResourceAsStream(DEFAULTS)) {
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
				Properties custom = new Properties();
				custom.load(reader);
				// a custom race list replaces the bundled races, and with them their settings
				if (custom.containsKey("races")) {
					properties.stringPropertyNames().stream()
							.filter(key -> key.startsWith("race."))
							.forEach(properties::remove);
				}
				properties.putAll(custom);
			} catch (IOException e) {
				throw new IllegalArgumentException("Cannot read properties file " + file, e);
			}
			sources.add(file.toString());
		}

		return new BattleConfig(properties, sources);
	}

	/**
	 * Where the settings came from, in the order they were read.
	 */
	public List<String> sources() {
		return sources;
	}

	public long seed() {
		return seed;
	}

	/**
	 * Race names, in the order the config lists them.
	 */
	public List<String> races() {
		return races;
	}

	public FleetKind fleetOf(String race) {
		return fleets.get(race);
	}

	/**
	 * The seed for one race's fleet: depends on the battle seed and the race's name only, so a
	 * race's fleet doesn't change when other races are added or removed.
	 */
	public long fleetSeed(String race) {
		return seed * 31 + race.hashCode();
	}

	/**
	 * Races this race has declared peace to. Peace is one-way, as in the game: the race won't
	 * fire on them, but they may still fire on it.
	 */
	public List<String> peaceOf(String race) {
		return peace.getOrDefault(race, List.of());
	}

	public ProtocolLevel protocol() {
		return protocol;
	}

	/**
	 * Where to save the battle report as JSON, if anywhere.
	 */
	public Optional<Path> reportFile() {
		return Optional.ofNullable(reportFile);
	}

	private static long parseSeed(String value) {
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("seed must be a whole number, but is '" + value + "'");
		}
	}

	private static List<String> parseRaces(String value) {
		List<String> names = split(value);
		Set<String> unique = new LinkedHashSet<>();
		for (String name : names) {
			if (!RACE_NAME.matcher(name).matches()) {
				throw new IllegalArgumentException(("race name '%s' may only contain letters, digits, '_' and '-', "
						+ "because it is also used in keys such as race.%s.fleet").formatted(name, name));
			}
			if (!unique.add(name)) {
				throw new IllegalArgumentException("race '" + name + "' is listed twice in races");
			}
		}
		if (unique.size() < 2) {
			throw new IllegalArgumentException("races must list at least 2 races, but lists " + unique.size());
		}
		return List.copyOf(unique);
	}

	private static Map<String, FleetKind> parseFleets(Properties properties, List<String> races) {
		Map<String, FleetKind> fleets = new LinkedHashMap<>();
		String fallback = properties.getProperty("fleet", "").trim();
		for (String race : races) {
			String key = "race." + race + ".fleet";
			String name = properties.getProperty(key, fallback).trim();
			if (name.isEmpty()) {
				throw new IllegalArgumentException("No fleet for race " + race + ": set " + key + ", or fleet for all races");
			}
			FleetKind kind = FleetKinds.named(name).orElseThrow(() -> new IllegalArgumentException(
					"Unknown fleet '%s' for race %s; known fleets: %s".formatted(name, race, String.join(", ", FleetKinds.names()))));
			fleets.put(race, kind);
		}
		return Map.copyOf(fleets);
	}

	private static Map<String, List<String>> parsePeace(Properties properties, List<String> races) {
		Map<String, List<String>> peace = new LinkedHashMap<>();
		for (String race : races) {
			String value = properties.getProperty("race." + race + ".peace", "").trim();
			List<String> others = value.isEmpty() ? List.of() : split(value);
			for (String other : others) {
				if (!races.contains(other)) {
					throw new IllegalArgumentException("race.%s.peace names %s, which is not in races".formatted(race, other));
				}
				if (other.equals(race)) {
					throw new IllegalArgumentException("race.%s.peace names the race itself".formatted(race));
				}
			}
			peace.put(race, List.copyOf(new LinkedHashSet<>(others)));
		}
		return Map.copyOf(peace);
	}

	private static ProtocolLevel parseProtocol(String value) {
		try {
			return ProtocolLevel.valueOf(value.toUpperCase());
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("protocol must be one of %s, but is '%s'"
					.formatted(Arrays.toString(ProtocolLevel.values()), value));
		}
	}

	/**
	 * Catches typos: every {@code race.*} key must name a listed race and a known setting.
	 */
	private static void checkRaceKeys(Properties properties, List<String> races) {
		for (String key : properties.stringPropertyNames()) {
			if (!key.startsWith("race.")) {
				continue;
			}
			String rest = key.substring("race.".length());
			int dot = rest.lastIndexOf('.');
			String race = dot < 0 ? rest : rest.substring(0, dot);
			String setting = dot < 0 ? "" : rest.substring(dot + 1);
			if (!races.contains(race)) {
				throw new IllegalArgumentException("Key " + key + " is for race " + race + ", which is not in races");
			}
			if (!setting.equals("fleet") && !setting.equals("peace")) {
				throw new IllegalArgumentException("Unknown key " + key + "; a race has only fleet and peace");
			}
		}
	}

	private static List<String> split(String value) {
		return Arrays.stream(value.split(","))
				.map(String::trim)
				.filter(part -> !part.isEmpty())
				.toList();
	}

	private static String required(Properties properties, String key) {
		String value = properties.getProperty(key);
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(key + " is not set");
		}
		return value.trim();
	}
}
