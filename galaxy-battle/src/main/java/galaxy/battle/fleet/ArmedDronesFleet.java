package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import galaxy.ship.Weapons;
import jme3utilities.math.noise.Generator;
import random.Distribution;

import java.util.ArrayList;
import java.util.List;

/**
 * A swarm of cheap drones with one small gun each: 32 to 63 groups of 1 to 19 ships. Dangerous to
 * unshielded ships, harmless to anything with real shields.
 */
public final class ArmedDronesFleet implements FleetKind {
	private static final List<ShipType> WASPS = List.of(
			new ShipType("wasp-mk1", new Engines(1.0), new Weapons(1, 1.0), new Shields()),
			new ShipType("wasp-mk2", new Engines(1.5), new Weapons(1, 1.5), new Shields(1.0)),
			new ShipType("wasp-mk3", new Engines(2.0), new Weapons(1, 2.0), new Shields(1.5))
	);

	@Override
	public String name() {
		return "armed-drones";
	}

	@Override
	public String description() {
		return "32-63 groups of up to 19 drones with one small gun each";
	}

	@Override
	public List<ShipGroup> generate(Race race, long seed) {
		Generator generator = new Generator(seed);
		int groups = generator.nextInt(32, 64);
		Distribution<WeightedShipGroup> distribution = new Distribution<>(List.of(
				new WeightedShipGroup(WASPS, 20, 1.0)
		));
		List<ShipGroup> fleet = new ArrayList<>(groups);
		for (int i = 0; i < groups; i++) {
			fleet.add(distribution.pick(generator).generate(generator, race, fleet.size() + 1));
		}
		return List.copyOf(fleet);
	}
}
