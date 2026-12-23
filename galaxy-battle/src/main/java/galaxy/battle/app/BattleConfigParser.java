package galaxy.battle.app;

import common.Settings;
import galaxy.battle.fleet.FleetKind;
import galaxy.battle.fleet.FleetKinds;
import galaxy.battle.report.ProtocolLevel;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Turns text settings into a {@link BattleConfig}, or fails with a message that says what to fix.
 */
final class BattleConfigParser {
	/** A race name has to work as part of a properties key such as {@code race.Red.fleet}. */
	private static final Pattern RACE_NAME = Pattern.compile("[\\p{L}\\p{N}_-]+");

	private final Settings settings;
	private final FleetKinds fleetKinds;

	BattleConfigParser(Settings settings, FleetKinds fleetKinds) {
		this.settings = settings;
		this.fleetKinds = fleetKinds;
	}

	BattleConfig parse() {
		long seed = seed();
		List<String> races = races();
		BattleConfig config = new BattleConfig(
				settings.sources(),
				seed,
				races,
				fleets(races),
				peace(races),
				protocol(),
				settings.value("report.file").map(Path::of)
		);
		checkRaceKeys(races);
		return config;
	}

	private long seed() {
		String value = settings.required("seed");
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException e) {
			throw new IllegalArgumentException("seed must be a whole number, but is '" + value + "'");
		}
	}

	private List<String> races() {
		List<String> names = split(settings.required("races"));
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

	private Map<String, FleetKind> fleets(List<String> races) {
		Map<String, FleetKind> fleets = new LinkedHashMap<>();
		for (String race : races) {
			String key = "race." + race + ".fleet";
			String name = settings.value(settings.keys().contains(key) ? key : "fleet").orElseThrow(() -> new IllegalArgumentException(
					"No fleet for race " + race + ": set " + key + ", or fleet for all races"));
			FleetKind kind = fleetKinds.named(name).orElseThrow(() -> new IllegalArgumentException(
					"Unknown fleet '%s' for race %s; known fleets: %s".formatted(name, race, String.join(", ", fleetKinds.names()))));
			fleets.put(race, kind);
		}
		return fleets;
	}

	private Map<String, List<String>> peace(List<String> races) {
		Map<String, List<String>> peace = new LinkedHashMap<>();
		for (String race : races) {
			List<String> others = settings.value("race." + race + ".peace").map(this::split).orElse(List.of());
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
		return peace;
	}

	private ProtocolLevel protocol() {
		String value = settings.required("protocol");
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
	private void checkRaceKeys(List<String> races) {
		for (String key : settings.keys()) {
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

	private List<String> split(String value) {
		return Arrays.stream(value.split(","))
				.map(String::trim)
				.filter(part -> !part.isEmpty())
				.toList();
	}
}
