package galaxy.battle.app;

import galaxy.battle.report.BattleReport;
import galaxy.battle.report.BattleReportJson;
import galaxy.battle.report.BattleSide;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.ProtocolLevel;
import galaxy.battle.report.Shot;
import galaxy.battle.report.ShotResult;
import galaxy.battle.report.Volley;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static galaxy.battle.report.ShotResult.*;
import static org.junit.jupiter.api.Assertions.*;

class BattleTextTest {

	private static final GroupState.GroupTech TECH = new GroupState.GroupTech(1, 1.5, 1, 1);

	/**
	 * Red's gunship (index 2) against Green's two drone groups (0 and 1).
	 */
	private final BattleReport report = new BattleReport(7, 3,
			List.of(new BattleSide("Green", true, List.of()), new BattleSide("Red", true, List.of("Green"))),
			List.of(
					group(0, "Green", "drone", 0, 3, 0),
					group(1, "Green", "shielded", 0, 1, 0),
					group(2, "Red", "gunship", 3, 1, 1)
			),
			List.of(
					new Volley(1, 2, List.of(shot(0, DESTROYED), shot(0, DESTROYED), shot(1, ALWAYS_SHIELDS))),
					new Volley(2, 2, List.of(shot(1, SHIELDS), shot(1, ALWAYS_SHIELDS))),
					new Volley(3, 2, List.of(shot(0, DESTROYED), shot(1, DESTROYED)))
			));

	@Test
	void protocol_merges_identical_lines_and_heads_rounds() {
		assertEquals(List.of(
				"Battle Protocol (ALL)",
				"",
				"Round 1",
				"Red gunship fires on Green drone : Destroyed  (x2)",
				"Red gunship fires on Green shielded : Shields",
				"",
				"Round 2",
				"Red gunship fires on Green shielded : Shields  (x2)",
				"",
				"Round 3",
				"Red gunship fires on Green drone : Destroyed",
				"Red gunship fires on Green shielded : Destroyed"
		), new BattleProtocol(report, ProtocolLevel.ALL).lines());
	}

	@Test
	void protocol_skips_rounds_with_nothing_to_show() {
		assertEquals(List.of(
				"Battle Protocol (HITS)",
				"",
				"Round 1",
				"Red gunship fires on Green drone : Destroyed  (x2)",
				"",
				"Round 3",
				"Red gunship fires on Green drone : Destroyed",
				"Red gunship fires on Green shielded : Destroyed"
		), new BattleProtocol(report, ProtocolLevel.HITS).lines());
		assertEquals(List.of(), new BattleProtocol(report, ProtocolLevel.OFF).lines());
	}

	@Test
	void group_tables_follow_the_opengs_layout() {
		List<String> lines = new BattleGroupTables(report, List.of("Red", "Green")).lines();

		assertEquals("Red Groups", lines.get(0));
		assertEquals("  #  T           D     W     S     C  T     Q  L", lines.get(2));
		assertEquals("  1  gunship  1.00  1.50  1.00  1.00  -  0.00  1  In_Battle", lines.get(3));
		assertEquals("Green Groups", lines.get(5));
	}

	@Test
	void statistics_name_the_winner() {
		List<String> lines = new BattleStatistics(report, List.of("Red", "Green"), Map.of("Red", "system")).lines();

		assertTrue(lines.contains("  Result             Red wins"), String.join("\n", lines));
		assertTrue(lines.contains("  Rounds             3"));
		assertTrue(lines.contains("  Ships destroyed    4 of 5 fighting"));
		assertTrue(lines.contains("  Shots fired        7: destroyed 4, shields 1, always shields 2"));
		assertTrue(lines.contains("  Witnesses          none"));
		assertTrue(lines.stream().anyMatch(line -> line.matches("  Red +system +1 +1 +0 +1 +10\\.00 +10\\.00 +Green +In_Battle")),
				String.join("\n", lines));
		assertTrue(lines.stream().anyMatch(line -> line.matches("  Green +- +2 +4 +4 +0 +40\\.00 +0\\.00 +- +Destroyed")),
				String.join("\n", lines));
	}

	@Test
	void bundled_config_runs_a_whole_battle() {
		BattleConfig config = BattleConfig.fromArgs();
		BattleReport battle = new BattleSimulation(config).fight();
		List<String> lines = new BattleText(config, battle).lines();

		assertTrue(battle.fought());
		assertEquals("Seed: 1337", lines.getFirst());
		assertTrue(lines.contains("Battle statistics"));
		assertTrue(lines.contains("Battle at Unidentified_Planet"));
		assertTrue(lines.contains("Yellow Groups"));
		assertTrue(lines.contains("Battle Protocol (HITS)"));
		assertEquals(battle, new BattleSimulation(BattleConfig.fromArgs()).fight(), "same config, same battle");
		BattleReportJson json = new BattleReportJson();
		assertEquals(battle, json.read(json.write(battle)));
	}

	private static Shot shot(int target, ShotResult result) {
		return new Shot(target, result);
	}

	private static GroupState group(int index, String race, String type, int guns, int before, int left) {
		return new GroupState(index, "id-" + index, race, new GroupState.ShipDesign(type, 1, guns, 1, 0, 0),
				TECH, "-", 0.0, 10.0, 1.0, 1.0, before, left, true);
	}
}
