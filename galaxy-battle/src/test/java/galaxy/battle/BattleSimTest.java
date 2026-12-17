package galaxy.battle;

import galaxy.Race;
import galaxy.ship.*;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BattleSimTest {

	private static final Logger logger = LoggerFactory.getLogger(BattleSimTest.class);

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Race yellow = new Race("Yellow");

	private final Map<Race, Collection<ShipGroup>> fleets = Map.of(
			red, new RandomSystemFleet(red).generateFleet(),
			green, new RandomSystemFleet(green).generateFleet(),
			blue, new RandomSystemFleet(blue).generateFleet(),
			yellow, new RandomSystemFleet(yellow).generateFleet()
	);

	@Test
	void test_battle_between_drones_and_fleet() {
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, new RandomSystemFleet(red).generateFleet(),
				green, new RandomDronesFleet(green).generateFleet()
		);

		BattleGenerator generator = new BattleGenerator(participants);

		Map<Race, Collection<ShipGroup>> result = generator.generate();

		assertEquals(1, result.size());
		assertTrue(result.containsKey(red));
	}

	@Test
	void test_battle_v2() {
		BattleGenerator generator = new BattleGenerator(fleets);
		Map<Race, Collection<ShipGroup>> result = generator.generate();

		assertEquals(1, result.size());
	}

	@Test
	void test_stalemate_ends_with_both_alive() {
		ShipType unbreakable = new ShipType("unbreakable", new Engines(0.0), new Weapons(1, 10.0), new Shields(188.0));

		Map<Race, Collection<ShipGroup>> result = assertTimeoutPreemptively(Duration.ofSeconds(5), () ->
				new BattleGenerator(Map.of(
						red, List.of(new ShipGroup(red, unbreakable)),
						green, List.of(new ShipGroup(green, unbreakable))
				)).generate());

		assertEquals(2, result.size());
	}

	@Test
	void test_weapons_with_attack_one_are_armed() {
		ShipType perforator = new ShipType("light-perf", new Engines(49.5), new Weapons(58, 1.0), new Shields(19.0), new CargoBay(1.0));
		ShipType drone = new ShipType("drone", new Engines(1.0));

		Map<Race, Collection<ShipGroup>> result = new BattleGenerator(Map.of(
				red, List.of(new ShipGroup(red, perforator)),
				green, List.of(new ShipGroup(green, drone))
		)).generate();

		assertEquals(1, result.size());
		assertTrue(result.containsKey(red));
	}

}
