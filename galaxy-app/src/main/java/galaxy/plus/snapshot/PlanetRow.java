package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;
import galaxy.race.RaceId;

/**
 * A planet as one line of a table. What a free planet can't have is empty.
 *
 * @param isOwn whether it belongs to the player
 */
public record PlanetRow(PlanetId id, String name, PlanetDetails details, boolean isOwn) {

	public String owner() {
		return details.owner().map(RaceId::value).orElse("");
	}

	public String size() {
		return new Amount(details.size()).text();
	}

	public String population() {
		return ofInhabited(details.population());
	}

	public String industry() {
		return ofInhabited(details.industry());
	}

	/**
	 * What it makes in the next turn, and how much of it.
	 */
	public String output() {
		return details.output().map(PlanetOutput::text).orElse("");
	}

	private String ofInhabited(double value) {
		return details.owner().map(owner -> new Amount(value).text()).orElse("");
	}
}
