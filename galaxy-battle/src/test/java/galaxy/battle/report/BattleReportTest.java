package galaxy.battle.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BattleReportTest {

	private static final GroupState.ShipDesign GUNSHIP = new GroupState.ShipDesign("gunship", 10, 2, 5, 5, 0);
	private static final GroupState.ShipDesign DRONE = new GroupState.ShipDesign("drone", 1, 0, 0, 0, 0);
	private static final GroupState.GroupTech TECH = new GroupState.GroupTech(1, 1, 1, 1);

	@Test
	void protocol_levels_show_what_opengs_shows() {
		assertFalse(ProtocolLevel.OFF.shows(ShotResult.DESTROYED));

		assertTrue(ProtocolLevel.HITS.shows(ShotResult.DESTROYED));
		assertFalse(ProtocolLevel.HITS.shows(ShotResult.SHIELDS));

		assertTrue(ProtocolLevel.MISSES.shows(ShotResult.SHIELDS));
		assertFalse(ProtocolLevel.MISSES.shows(ShotResult.ALWAYS_SHIELDS));

		assertTrue(ProtocolLevel.ALL.shows(ShotResult.ALWAYS_SHIELDS));
		assertEquals(ProtocolLevel.MISSES, ProtocolLevel.DEFAULT);
	}

	@Test
	void winner_and_witness() {
		BattleReport report = new BattleReport(7, 2,
				List.of(
						new BattleSide("Blue", false, List.of()),
						new BattleSide("Green", true, List.of("Red")),
						new BattleSide("Red", true, List.of("Green"))
				),
				List.of(
						group(0, "Blue", DRONE, 5, 5, false),
						group(1, "Green", DRONE, 2, 0, true),
						group(2, "Red", GUNSHIP, 1, 1, true)
				),
				List.of(
						new Volley(1, 2, List.of(new Shot(1, ShotResult.DESTROYED), new Shot(1, ShotResult.SHIELDS))),
						new Volley(2, 2, List.of(new Shot(1, ShotResult.DESTROYED)))
				));

		assertTrue(report.fought());
		assertEquals(List.of("Green", "Red"), report.fighters());
		assertEquals(List.of("Blue"), report.witnesses());
		assertEquals(List.of("Red"), report.survivingFighters());
		assertFalse(report.stalemate());
		assertEquals(List.of("Red"), report.winners());
		assertEquals(3, report.shotsTotal());
		assertEquals(2, report.shots(ShotResult.DESTROYED));
		assertEquals(1, report.shots(ShotResult.SHIELDS));
		assertEquals(2, report.shipsBefore("Green"));
		assertEquals(0, report.shipsLeft("Green"));
		assertEquals(2, report.group(1).lost());
	}

	@Test
	void enemies_both_alive_is_a_stalemate() {
		BattleReport report = new BattleReport(7, 1,
				List.of(
						new BattleSide("Green", true, List.of("Red")),
						new BattleSide("Red", true, List.of("Green"))
				),
				List.of(
						group(0, "Green", GUNSHIP, 1, 1, true),
						group(1, "Red", GUNSHIP, 1, 1, true)
				),
				List.of(new Volley(1, 0, List.of(new Shot(1, ShotResult.SHIELDS)))));

		assertTrue(report.stalemate());
		assertEquals(List.of(), report.winners());
	}

	@Test
	void no_battle_has_no_winner() {
		BattleReport report = new BattleReport(7, 0,
				List.of(new BattleSide("Green", false, List.of()), new BattleSide("Red", false, List.of())),
				List.of(group(0, "Green", DRONE, 1, 1, false), group(1, "Red", DRONE, 1, 1, false)),
				List.of());

		assertFalse(report.fought());
		assertEquals(List.of(), report.winners());
		assertEquals(List.of("Green", "Red"), report.witnesses());
	}

	@Test
	void group_indexes_must_match_positions() {
		assertThrows(IllegalArgumentException.class, () -> new BattleReport(7, 0,
				List.of(), List.of(group(1, "Red", DRONE, 1, 1, false)), List.of()));
	}

	@Test
	void survives_json_save_and_load(@TempDir Path dir) {
		BattleReport report = new BattleReport(-42, 1,
				List.of(new BattleSide("Green", true, List.of("Red")), new BattleSide("Red", true, List.of("Green"))),
				List.of(group(0, "Green", DRONE, 3, 2, true), group(1, "Red", GUNSHIP, 1, 1, true)),
				List.of(new Volley(1, 1, List.of(new Shot(0, ShotResult.DESTROYED), new Shot(0, ShotResult.ALWAYS_SHIELDS)))));

		BattleReportJson reportJson = new BattleReportJson();
		String json = reportJson.write(report);
		assertEquals(report, reportJson.read(json));
		assertFalse(json.contains("winners"), "derived values are not saved");

		Path file = dir.resolve("battle.json");
		reportJson.save(report, file);
		assertEquals(report, reportJson.load(file));
	}

	@Test
	void reading_something_else_fails_clearly() {
		assertThrows(IllegalArgumentException.class, () -> new BattleReportJson().read("[1, 2, 3]"));
	}

	private static GroupState group(int index, String race, GroupState.ShipDesign design, int before, int left, boolean inBattle) {
		return new GroupState(index, "id-" + index, race, design, TECH, "-", 0.0, 10.0, 1.0, 1.0, before, left, inBattle);
	}
}
