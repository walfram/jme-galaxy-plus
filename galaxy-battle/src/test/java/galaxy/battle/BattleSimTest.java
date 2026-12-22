package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.Shot;
import galaxy.battle.report.ShotResult;
import galaxy.battle.report.Volley;
import galaxy.ship.*;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

public class BattleSimTest {

	private static final long SEED = 1337;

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

		BattleReport report = new BattleGenerator(participants, SEED).generate();
		Map<Race, Collection<ShipGroup>> result = new Survivors(participants, report).value();

		assertEquals(1, result.size());
		assertTrue(result.containsKey(red));
		assertEquals(List.of("Red"), report.winners());
		assertEquals(0, report.shipsLeft("Green"));
	}

	@Test
	void test_battle_v2() {
		BattleReport report = new BattleGenerator(fleets, SEED).generate();
		Map<Race, Collection<ShipGroup>> result = new Survivors(fleets, report).value();

		assertEquals(1, result.size());
		assertEquals(1, report.winners().size());
		assertFalse(report.stalemate());
		assertTrue(report.rounds() > 1);
		assertReportIsConsistent(report);
	}

	@Test
	void test_stalemate_ends_with_both_alive() {
		ShipType unbreakable = new ShipType("unbreakable", new Engines(0.0), new Weapons(1, 10.0), new Shields(188.0));
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, List.of(new ShipGroup(red, unbreakable)),
				green, List.of(new ShipGroup(green, unbreakable))
		);

		BattleReport report = assertTimeoutPreemptively(Duration.ofSeconds(5), () ->
				new BattleGenerator(participants, SEED).generate());

		assertFalse(report.fought(), "neither can hurt the other, so no battle starts");
		assertEquals(List.of("Green", "Red"), report.witnesses());
		assertEquals(2, new Survivors(participants, report).value().size());
	}

	@Test
	void test_battle_that_ends_in_stalemate() {
		ShipType unbreakable = new ShipType("unbreakable", new Engines(0.0), new Weapons(1, 10.0), new Shields(188.0));
		ShipType drone = new ShipType("drone", new Engines(1.0));
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, List.of(new ShipGroup(red, unbreakable), new ShipGroup(red, drone, 3)),
				green, List.of(new ShipGroup(green, unbreakable))
		);

		BattleReport report = new BattleGenerator(participants, SEED).generate();

		assertTrue(report.fought());
		assertTrue(report.stalemate());
		assertEquals(List.of(), report.winners());
		assertEquals(1, report.shipsLeft("Red"), "only Red's unbreakable ship survives the drones");
		assertEquals(1, report.shipsLeft("Green"));
		assertReportIsConsistent(report);
	}

	@Test
	void test_weapons_with_attack_one_are_armed() {
		ShipType perforator = new ShipType("light-perf", new Engines(49.5), new Weapons(58, 1.0), new Shields(19.0), new CargoBay(1.0));
		ShipType drone = new ShipType("drone", new Engines(1.0));
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, List.of(new ShipGroup(red, perforator)),
				green, List.of(new ShipGroup(green, drone))
		);

		BattleReport report = new BattleGenerator(participants, SEED).generate();
		Map<Race, Collection<ShipGroup>> result = new Survivors(participants, report).value();

		assertEquals(1, result.size());
		assertTrue(result.containsKey(red));
	}

	/**
	 * From the notes: the stone {@code 0 1 9 189 0} can only be hurt by an attack above about 25.2.
	 */
	@Test
	void barrel_sometimes_destroys_the_stone_but_calibre_20_never_does() {
		ShipType stone = new ShipType("stone", new Engines(0.0), new Weapons(1, 9.0), new Shields(189.0));
		ShipType barrel = new ShipType("barrel", new Engines(49.5), new Weapons(1, 29.5), new Shields(19.0), new CargoBay(1.0));
		ShipType weakBarrel = new ShipType("weak-barrel", new Engines(49.5), new Weapons(1, 20.0), new Shields(19.0), new CargoBay(1.0));

		assertTrue(stoneLosses(stone, barrel) > 0, "a calibre 29.5 barrel must sometimes destroy the stone");
		assertEquals(0, stoneLosses(stone, weakBarrel), "a calibre 20 barrel can never destroy the stone");
	}

	private long stoneLosses(ShipType stone, ShipType barrel) {
		return IntStream.range(0, 200)
				.mapToObj(seed -> new BattleGenerator(Map.of(
						red, List.of(new ShipGroup(red, stone)),
						green, List.of(new ShipGroup(green, barrel))
				), seed).generate())
				.filter(report -> report.shipsLeft("Red") == 0)
				.count();
	}

	/**
	 * From the notes: a heavy perforator {@code 49.5 29 2 18.5 1} against one shielded drone
	 * {@code 1 0 0 3 0} fires more than once per round; each shot has a chance of about 11%.
	 */
	@Test
	void many_guns_fire_many_times_at_one_target() {
		ShipType perforator = new ShipType("heavy-perf", new Engines(49.5), new Weapons(29, 2.0), new Shields(18.5), new CargoBay(1.0));
		ShipType drone = new ShipType("drone", new Engines(1.0), new Shields(3.0));
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, List.of(new ShipGroup(red, perforator)),
				green, List.of(new ShipGroup(green, drone))
		);

		BattleReport report = new BattleGenerator(participants, SEED).generate();

		assertEquals(List.of("Red"), report.winners());
		Volley last = report.volleys().getLast();
		assertTrue(report.shotsTotal() > 1, "expected several shots, got " + report.shotsTotal());
		assertEquals(ShotResult.DESTROYED, last.shots().getLast().result());
		assertEquals(1, report.shots(ShotResult.DESTROYED));
		assertTrue(report.volleys().stream().allMatch(volley -> volley.shots().size() <= 29));
	}

	@Test
	void every_armed_ship_fires_at_most_once_per_round() {
		BattleReport report = new BattleGenerator(fleets, SEED).generate();

		Map<Integer, Map<Integer, Integer>> volleysPerRound = new HashMap<>();
		for (Volley volley : report.volleys()) {
			volleysPerRound.computeIfAbsent(volley.round(), round -> new HashMap<>())
					.merge(volley.attacker(), 1, Integer::sum);
		}
		volleysPerRound.forEach((round, counts) -> counts.forEach((group, count) ->
				assertTrue(count <= report.group(group).before(),
						"round %d: group %d fired %d times with %d ships".formatted(round, group, count, report.group(group).before()))));
	}

	@Test
	void race_at_peace_with_everyone_only_watches() {
		for (Race other : List.of(red, green, blue)) {
			yellow.declarePeaceTo(other);
			other.declarePeaceTo(yellow);
		}

		BattleReport report = new BattleGenerator(fleets, SEED).generate();

		assertEquals(List.of("Yellow"), report.witnesses());
		assertFalse(report.fighters().contains("Yellow"));
		report.groupsOf("Yellow").forEach(group -> {
			assertFalse(group.inBattle());
			assertEquals(group.before(), group.left());
		});
		List<Integer> yellowGroups = report.groupsOf("Yellow").stream().map(GroupState::index).toList();
		assertTrue(report.volleys().stream()
				.flatMap(volley -> volley.shots().stream())
				.noneMatch(shot -> yellowGroups.contains(shot.target())));
		assertFalse(report.winners().contains("Yellow"));
		assertReportIsConsistent(report);
	}

	@Test
	void unarmed_race_at_peace_is_still_attacked_by_a_race_at_war_with_it() {
		Map<Race, Collection<ShipGroup>> participants = Map.of(
				red, new RandomSystemFleet(red).generateFleet(),
				green, new RandomDronesFleet(green).generateFleet()
		);
		green.declarePeaceTo(red);

		BattleReport report = new BattleGenerator(participants, SEED).generate();

		assertEquals(List.of("Green", "Red"), report.fighters());
		assertEquals(0, report.shipsLeft("Green"));
	}

	@Test
	void same_seed_gives_the_same_battle() {
		BattleReport first = new BattleGenerator(fleets, SEED).generate();
		BattleReport second = new BattleGenerator(fleets, SEED).generate();
		BattleReport other = new BattleGenerator(fleets, SEED + 1).generate();

		assertEquals(first, second);
		assertNotEquals(first.volleys(), other.volleys());
	}

	@Test
	void fleets_are_not_changed_by_the_battle() {
		Map<ShipGroup, Integer> sizes = new HashMap<>();
		fleets.values().forEach(groups -> groups.forEach(group -> sizes.put(group, group.groupSize())));

		new BattleGenerator(fleets, SEED).generate();

		sizes.forEach((group, size) -> assertEquals(size, group.groupSize()));
	}

	@Test
	void survivors_match_the_report() {
		BattleReport report = new BattleGenerator(fleets, SEED).generate();
		Map<Race, Collection<ShipGroup>> survivors = new Survivors(fleets, report).value();

		survivors.forEach((race, groups) -> assertEquals(
				report.shipsLeft(race.raceId().value()),
				groups.stream().mapToLong(ShipGroup::groupSize).sum()));
	}

	/**
	 * Replays the volleys and checks they could have happened: attackers were alive, targets were
	 * alive enemies, and the losses add up to the counts in the report.
	 */
	private static void assertReportIsConsistent(BattleReport report) {
		int[] alive = report.groups().stream().mapToInt(GroupState::before).toArray();
		int round = 1;
		for (Volley volley : report.volleys()) {
			assertTrue(volley.round() >= round, "rounds go backwards");
			round = volley.round();
			assertTrue(volley.round() <= report.rounds());
			assertFalse(volley.shots().isEmpty());

			GroupState attacker = report.group(volley.attacker());
			assertTrue(attacker.inBattle());
			assertTrue(attacker.design().guns() > 0);
			assertTrue(alive[volley.attacker()] > 0, "a destroyed group fired");
			assertTrue(volley.shots().size() <= attacker.design().guns());

			for (Shot shot : volley.shots()) {
				GroupState target = report.group(shot.target());
				assertNotEquals(attacker.race(), target.race());
				assertTrue(alive[shot.target()] > 0, "a destroyed group was shot at");
				if (shot.result() == ShotResult.DESTROYED) {
					alive[shot.target()]--;
				}
			}
		}
		for (GroupState group : report.groups()) {
			assertEquals(group.left(), alive[group.index()], "losses of group " + group.index());
		}
	}
}
