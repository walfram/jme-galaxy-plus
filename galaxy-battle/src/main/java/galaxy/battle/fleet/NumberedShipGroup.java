package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.cargo.EmptyCargo;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * A fresh group at tech level 1 with no cargo. Its id is the race and the group's number, such
 * as {@code Red-17}, so the same fleet always has the same ids, and reports are easy to read.
 *
 * @param number the group's number in its fleet, counted from 1
 */
record NumberedShipGroup(Race race, int number, ShipType type, int size) {

	ShipGroup shipGroup() {
		return new ShipGroup(
				new ShipGroupId(race.raceId().value() + "-" + number),
				race,
				type,
				size,
				new TechLevels(),
				new EmptyCargo()
		);
	}
}
