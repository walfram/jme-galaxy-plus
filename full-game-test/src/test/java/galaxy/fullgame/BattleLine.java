package galaxy.fullgame;

import galaxy.battle.report.BattleReport;
import galaxy.context.PlanetBattle;

import java.util.List;
import java.util.stream.Collectors;

/**
 * A battle in one line: who fought where, with how many ships before and after, and how it ended.
 */
final class BattleLine {
	private final PlanetBattle battle;

	BattleLine(PlanetBattle battle) {
		this.battle = battle;
	}

	String text() {
		BattleReport report = battle.report();
		List<String> destroyed = report.fighters().stream().filter(race -> report.shipsLeft(race) == 0).toList();
		return "battle at #%s between %s".formatted(battle.planet().planetId().value(), report.fighters().stream()
				.map(race -> "%s (%d -> %d ships)".formatted(race, report.shipsBefore(race), report.shipsLeft(race)))
				.collect(Collectors.joining(" and ")))
				+ (report.winners().isEmpty() ? ", no winner" : part("winner", report.winners()))
				+ part("destroyed", destroyed)
				+ part("witness", report.witnesses());
	}

	private String part(String label, List<String> races) {
		return races.isEmpty() ? "" : ", %s: %s".formatted(label, String.join(" and ", races));
	}
}
