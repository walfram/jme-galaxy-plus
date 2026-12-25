package galaxy.context;

import galaxy.GalaxyConstants;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;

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
		double range = GalaxyConstants.SENDING_RANGE * race.techLevels().engines().rounded().value();
		return planets.ownedBy(race).stream()
				.anyMatch(planet -> map.distance(planet.coordinates(), destination.coordinates()) <= range);
	}
}
