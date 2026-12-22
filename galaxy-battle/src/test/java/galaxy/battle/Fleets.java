package galaxy.battle;

import galaxy.Race;
import galaxy.battle.fleet.DronesFleet;
import galaxy.battle.fleet.SystemFleet;
import galaxy.ship.ShipGroup;

import java.util.List;

/**
 * Test fleets, seeded by race id so that test battles are repeatable.
 */
final class Fleets {
	private Fleets() {
	}

	static List<ShipGroup> system(Race race) {
		return new SystemFleet().generate(race, race.raceId().value().hashCode());
	}

	static List<ShipGroup> drones(Race race) {
		return new DronesFleet().generate(race, 42);
	}
}
