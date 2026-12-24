package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.ShotResult;
import galaxy.battle.report.Volley;
import galaxy.ship.*;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Battles between a few hand-made ships. Whole fleets are tested in {@code galaxy-battle}, with the
 * simulator's built-in fleets.
 */
class BattleGeneratorTest {

	private static final long SEED = 1337;

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");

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

}
