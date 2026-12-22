package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.cargo.EmptyCargo;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import jme3utilities.math.noise.Generator;
import random.Weighted;

import java.util.List;

/**
 * One part of a fleet: groups of a random type from {@code types}, each of 1 to
 * {@code maxShipsPerGroup - 1} ships, picked with the given weight.
 */
record WeightedShipGroup(List<ShipType> types, int maxShipsPerGroup, double weight) implements Weighted {

	/**
	 * @param number the group's number in its fleet, counted from 1
	 */
	ShipGroup generate(Generator generator, Race race, int number) {
		ShipType type = generator.pick(types);
		int size = maxShipsPerGroup <= 2 ? 1 : generator.nextInt(1, maxShipsPerGroup);
		return group(race, number, type, size);
	}

	/**
	 * A fresh group at tech level 1 with no cargo. Its id is the race and the group's number, such
	 * as {@code Red-17}, so the same fleet always has the same ids, and reports are easy to read.
	 */
	static ShipGroup group(Race race, int number, ShipType type, int size) {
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
