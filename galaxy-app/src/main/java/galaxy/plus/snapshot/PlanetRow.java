package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;
import galaxy.race.RaceId;

/**
 * A planet as one line of a table. What a free planet can't have is empty.
 *
 * @param isOwn whether it belongs to the player
 */
public record PlanetRow(PlanetSnapshot planet, boolean isOwn) {

	public PlanetId id() {
		return planet.id();
	}

	public String name() {
		return planet.name();
	}

	public String owner() {
		return planet.owner().map(RaceId::value).orElse("");
	}

	public String size() {
		return new Amount(planet.size()).text();
	}

	public String population() {
		return ofInhabited(planet.population());
	}

	public String industry() {
		return ofInhabited(planet.industry());
	}

	/**
	 * What it makes in the next turn, and how much of it.
	 */
	public String output() {
		return planet.output().map(PlanetOutput::text).orElse("");
	}

	private String ofInhabited(double value) {
		return planet.owner().map(owner -> new Amount(value).text()).orElse("");
	}
}
