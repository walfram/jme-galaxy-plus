package galaxy.plus.snapshot;

import galaxy.ship.ShipGroupId;

import java.util.Optional;

/**
 * A ship group as one line of a table.
 *
 * @param planet name of the one it is at, empty between planets
 */
public record ShipGroupRow(ShipGroupSnapshot group, Optional<String> planet) {

	public ShipGroupId id() {
		return group.id();
	}

	public String design() {
		return group.design().name();
	}

	public String ships() {
		return String.valueOf(group.ships());
	}

	/**
	 * What is on board, or an empty text if nothing is.
	 */
	public String cargo() {
		return group.hold().text().orElse("");
	}

	/**
	 * The fleet it is in, or an empty text if it is in none.
	 */
	public String fleet() {
		return group.fleet().orElse("");
	}

	public String place() {
		return planet.orElse("On the way");
	}

	/**
	 * Where it goes, or an empty text if it stays.
	 */
	public String destination() {
		return group.journey().map(Journey::destination).orElse("");
	}

	/**
	 * How long it takes to get there, or an empty text if it stays.
	 */
	public String arrival() {
		return group.journey().map(journey -> new Turns(journey.turns()).text()).orElse("");
	}
}
