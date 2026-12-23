package galaxy.battle.app;

import common.Settings;
import galaxy.battle.fleet.FleetKind;
import galaxy.battle.fleet.FleetKinds;
import galaxy.battle.report.ProtocolLevel;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Battle simulator settings. The bundled {@value #DEFAULTS} is always read first; a custom file,
 * if given, is laid over it, so it only needs the keys it changes.
 * <p>
 * Every value is read and checked when the config is loaded, so a mistake is reported before any
 * battle is fought.
 */
public final class BattleConfig {
	static final String DEFAULTS = "battle.properties";

	private final List<String> sources;
	private final long seed;
	private final List<String> races;
	private final Map<String, FleetKind> fleets;
	private final Map<String, List<String>> peace;
	private final ProtocolLevel protocol;
	private final Optional<Path> reportFile;

	/**
	 * Expects checked values; {@link BattleConfigParser} does the checking.
	 */
	BattleConfig(List<String> sources, long seed, List<String> races, Map<String, FleetKind> fleets,
			Map<String, List<String>> peace, ProtocolLevel protocol, Optional<Path> reportFile) {
		this.sources = List.copyOf(sources);
		this.seed = seed;
		this.races = List.copyOf(races);
		this.fleets = Map.copyOf(fleets);
		this.peace = Map.copyOf(peace);
		this.protocol = protocol;
		this.reportFile = reportFile;
	}

	/**
	 * Takes no arguments, or one: the path of a custom properties file.
	 */
	public static BattleConfig fromArgs(String... args) {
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
	public static BattleConfig load() {
		return new BattleConfigParser(Settings.bundled(DEFAULTS), new FleetKinds()).parse();
	}

	/**
	 * @param customFile a file to lay over the defaults
	 */
	public static BattleConfig load(Path customFile) {
		Settings defaults = Settings.bundled(DEFAULTS);
		Settings custom = Settings.file(customFile);
		// a custom race list replaces the bundled races, and with them their settings
		Settings base = custom.keys().contains("races") ? defaults.without("race.") : defaults;
		return new BattleConfigParser(base.overlaidWith(custom), new FleetKinds()).parse();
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
		return reportFile;
	}
}
