package galaxy.upgrade;

import galaxy.ship.Engines;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JointUpgradeTest {
	private static final ShipType DRONE = new ShipType("Drone", new Engines(1.0));

	private final ShipUpgrade slow = drones(1.0, 2.0);
	private final ShipUpgrade fast = drones(1.5, 3.0);
	private final double cost = slow.cost() + fast.cost();

	@Test
	void should_give_all_of_it_if_there_is_enough_effort() {
		JointUpgrade upgrade = new JointUpgrade(List.of(slow, fast), cost + 1.0);

		assertEquals(List.of(slow, fast), upgrade.affordable());
		assertEquals(cost, upgrade.spent(), 1e-9);
	}

	@Test
	void should_give_each_the_same_part_if_there_is_not() {
		JointUpgrade upgrade = new JointUpgrade(List.of(slow, fast), cost / 2.0);

		assertEquals(List.of(engines(1.33), engines(2.0)), upgrade.affordable().stream().map(ShipUpgrade::levels).toList());
	}

	@Test
	void should_never_spend_more_than_there_is() {
		for (double part = 0.01; part < 1.0; part += 0.01) {
			JointUpgrade upgrade = new JointUpgrade(List.of(slow, fast), cost * part);

			assertTrue(upgrade.spent() <= upgrade.effort());
		}
	}

	@Test
	void should_be_refused_without_effort_or_if_some_ships_gain_nothing() {
		assertTrue(new JointUpgrade(List.of(slow, fast), 1.0).isPossible());
		assertFalse(new JointUpgrade(List.of(slow, fast), 0.0).isPossible());
		assertFalse(new JointUpgrade(List.of(slow, drones(2.0, 2.0)), 1.0).isPossible());
	}

	@Test
	void should_never_lower_a_level() {
		ShipUpgrade worse = drones(3.0, 2.0);

		assertEquals(engines(3.0), worse.levels());
		assertEquals(0.0, worse.cost());
	}

	private ShipUpgrade drones(double current, double wanted) {
		return new ShipUpgrade(DRONE, 3, engines(current), engines(wanted));
	}

	private TechLevels engines(double level) {
		return new TechLevels(level, 0.0, 0.0, 0.0);
	}
}
