package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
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
		return new NumberedShipGroup(race, number, type, size).shipGroup();
	}
}
