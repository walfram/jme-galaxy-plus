package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import jme3utilities.math.noise.Generator;

import java.util.List;
import java.util.stream.IntStream;

/**
 * 1 to 255 unarmed drones of one random type, one ship per group. It can't hurt anyone.
 */
public final class DronesFleet implements FleetKind {
	private static final List<ShipType> DRONES = List.of(
			new ShipType("drone-mk-1", new Engines(1)),
			new ShipType("drone-mk-2", new Engines(1), new Shields(1)),
			new ShipType("drone-mk-3", new Engines(1.5), new Shields(1.5)),
			new ShipType("drone-mk-4", new Engines(1), new Shields(3))
	);

	@Override
	public String name() {
		return "drones";
	}

	@Override
	public String description() {
		return "1-255 unarmed drones of one type, one ship per group";
	}

	@Override
	public List<ShipGroup> generate(Race race, long seed) {
		Generator generator = new Generator(seed);
		int count = generator.nextInt(1, 256);
		ShipType type = generator.pick(DRONES);
		return IntStream.rangeClosed(1, count).mapToObj(number -> new NumberedShipGroup(race, number, type, 1).shipGroup()).toList();
	}
}
