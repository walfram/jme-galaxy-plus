package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.CargoBay;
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
 * A mixed defence fleet of 256 groups: 35–45% unarmed drone groups as cover, the rest perforators
 * (many weak guns) and turrets (few strong guns), from 3:2 to 2:3.
 */
public final class SystemFleet implements FleetKind {
	private static final int FLEET_SIZE = 256;

	private static final List<ShipType> DRONES = List.of(
			new ShipType("drone-mk-1", new Engines(1)),
			new ShipType("drone-mk-2", new Engines(1), new Shields(1)),
			new ShipType("drone-mk-3", new Engines(1.5), new Shields(1.5)),
			new ShipType("drone-mk-4", new Engines(1), new Shields(3))
	);

	private static final List<ShipType> TURRETS = List.of(
			new ShipType("barrel-mk1", new Engines(49.0), new Weapons(1, 15.0), new Shields(1.0), new CargoBay(1.0)),
			new ShipType("barrel-mk2", new Engines(49.0), new Weapons(1, 21.0), new Shields(1.0), new CargoBay(1.0)),
			new ShipType("barrel-mk3", new Engines(49.0), new Weapons(1, 31.0), new Shields(1.0), new CargoBay(1.0)),
			new ShipType("cruiser-mk1", new Engines(49.0), new Weapons(5, 8.0), new Shields(1.0), new CargoBay(1.0)),
			new ShipType("cruiser-mk2", new Engines(49.0), new Weapons(5, 12.0), new Shields(1.0), new CargoBay(1.0))
	);

	private static final List<ShipType> PERFORATORS = List.of(
			new ShipType("light-perf-mk1", new Engines(50.0), new Weapons(60, 1.0), new Shields(10.0), new CargoBay(1.0)),
			new ShipType("light-perf-mk2", new Engines(50.0), new Weapons(60, 1.2), new Shields(10.0), new CargoBay(1.0)),
			new ShipType("light-perf-mk3", new Engines(50.0), new Weapons(60, 1.5), new Shields(10.0), new CargoBay(1.0)),
			new ShipType("heavy-perf-mk1", new Engines(50.0), new Weapons(70, 2.0), new Shields(10.0), new CargoBay(1.0)),
			new ShipType("heavy-perf-mk2", new Engines(50.0), new Weapons(70, 2.5), new Shields(10.0), new CargoBay(1.0))
	);

	@Override
	public String name() {
		return "system";
	}

	@Override
	public String description() {
		return "256 groups: unarmed drones as cover, perforators and turrets";
	}

	@Override
	public List<ShipGroup> generate(Race race, long seed) {
		Generator generator = new Generator(seed);

		double dronesRatio = generator.nextDouble(0.35, 0.45);
		int droneAmount = (int) (FLEET_SIZE * dronesRatio);
		int remainder = FLEET_SIZE - droneAmount;

		double perfRatio = generator.nextDouble(3.0 / 5.0, 3.0 / 2.0);
		int perfAmount = (int) (remainder * perfRatio);
		int turretAmount = remainder - perfAmount;

		Distribution<WeightedShipGroup> distribution = new Distribution<>(List.of(
				new WeightedShipGroup(DRONES, 99, droneAmount),
				new WeightedShipGroup(PERFORATORS, 4, perfAmount),
				new WeightedShipGroup(TURRETS, 4, turretAmount)
		));

		List<ShipGroup> fleet = new ArrayList<>(FLEET_SIZE);
		while (fleet.size() < FLEET_SIZE) {
			fleet.add(distribution.pick(generator).generate(generator, race, fleet.size() + 1));
		}
		return List.copyOf(fleet);
	}
}
