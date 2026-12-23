package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FleetKindsTest {

	private final Race red = new Race("Red");
	private final FleetKinds kinds = new FleetKinds();

	@Test
	void kinds_are_found_by_name() {
		assertEquals(List.of("system", "drones", "armed-drones"), kinds.names());
		assertTrue(kinds.named("cruisers").isEmpty());
	}

	@ParameterizedTest
	@ValueSource(strings = {"system", "drones", "armed-drones"})
	void same_seed_gives_the_same_fleet(String name) {
		FleetKind kind = kinds.named(name).orElseThrow();

		assertEquals(describe(kind.generate(red, 7)), describe(kind.generate(red, 7)));
		assertNotEquals(describe(kind.generate(red, 7)), describe(kind.generate(red, 8)));
	}

	@ParameterizedTest
	@ValueSource(strings = {"system", "drones", "armed-drones"})
	void fleet_belongs_to_the_race(String name) {
		List<ShipGroup> fleet = kinds.named(name).orElseThrow().generate(red, 7);

		assertFalse(fleet.isEmpty());
		assertTrue(fleet.stream().allMatch(group -> group.owner().equals(red) && group.groupSize() > 0));
		assertEquals("Red-1", fleet.getFirst().shipGroupId().value());
		assertEquals("Red-" + fleet.size(), fleet.getLast().shipGroupId().value());
	}

	@Test
	void drones_are_unarmed_and_armed_drones_are_not() {
		assertTrue(new DronesFleet().generate(red, 7).stream().allMatch(group -> group.type().weapons().guns() == 0));
		assertTrue(new ArmedDronesFleet().generate(red, 7).stream().allMatch(group -> group.type().weapons().guns() == 1));
	}

	@Test
	void system_fleet_has_256_groups() {
		assertEquals(256, new SystemFleet().generate(red, 7).size());
	}

	private static List<String> describe(List<ShipGroup> fleet) {
		return fleet.stream().map(group -> group.type().name() + "x" + group.groupSize()).toList();
	}
}
