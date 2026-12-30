package galaxy.plus.game.command;

import galaxy.planet.PlanetId;
import galaxy.ship.ShipGroupId;

/**
 * What has become of ships at a planet that the player wanted to do something with.
 */
public sealed interface ShipOutcome {

	/**
	 * They are still there, and probably the ones to do something else with next.
	 *
	 * @param ships has another ID than before if the others of its group stayed behind
	 */
	record Stayed(PlanetId planet, ShipGroupId ships) implements ShipOutcome {
	}

	/**
	 * The player no longer has them.
	 *
	 * @param planet where they were
	 */
	record Gone(PlanetId planet) implements ShipOutcome {
	}

	/**
	 * Nothing has changed.
	 *
	 * @param reason for the player to read
	 */
	record Refused(String reason) implements ShipOutcome {
	}
}
