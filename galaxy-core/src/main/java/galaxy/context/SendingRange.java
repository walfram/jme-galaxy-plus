package galaxy.context;

import galaxy.GalaxyConstants;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;

import java.util.Comparator;
import java.util.Locale;

/**
 * Where a race can send ships: anywhere close enough to one of its own planets, no matter where the ships
 * are. Its engine level decides what is close enough. Port of OpenGS's {@code Galaxy.canSendTo}.
 */
public final class SendingRange {

	private final Race race;
	private final Planets planets;
	private final GalaxyMap map;

	public SendingRange(Race race, Planets planets, GalaxyMap map) {
		this.race = race;
		this.planets = planets;
		this.map = map;
	}

	public boolean covers(Planet destination) {
		return planets.ownedBy(race).stream().anyMatch(planet -> distance(planet, destination) <= range());
	}

	/**
	 * Tells a player how much too far away a planet is.
	 *
	 * @param name what the player calls the planet, because its real name may be unknown to them
	 */
	public String explain(Planet destination, String name) {
		return planets.ownedBy(race).stream()
				.min(Comparator.comparingDouble(planet -> distance(planet, destination)))
				.map(nearest -> String.format(Locale.ROOT, "Planet %s is too far away: %.2f from %s, the nearest planet of %s, whose engines reach %.2f",
						name, distance(nearest, destination), nearest.name(), race.raceId().value(), range()))
				.orElseGet(() -> "%s has no planets left to send ships from".formatted(race.raceId().value()));
	}

	private double range() {
		return GalaxyConstants.SENDING_RANGE * race.techLevels().engines().rounded().value();
	}

	private double distance(Planet from, Planet to) {
		return map.distance(from.coordinates(), to.coordinates());
	}
}
