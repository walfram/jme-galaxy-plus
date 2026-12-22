package galaxy.battle.app;

import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;
import galaxy.battle.report.ProtocolLevel;
import galaxy.battle.report.Shot;
import galaxy.battle.report.Volley;

import java.util.ArrayList;
import java.util.List;

/**
 * The shots of a battle in OpenGS's protocol format, {@code Red barrel-mk1 fires on Green drone-mk-2 : Destroyed},
 * under a heading per round.
 * <p>
 * OpenGS prints a line per shot. Here identical lines in a row are printed once with their count,
 * such as {@code (x12)}, because a big battle has hundreds of thousands of shots.
 */
public final class BattleProtocol {
	private final BattleReport report;
	private final ProtocolLevel level;

	public BattleProtocol(BattleReport report, ProtocolLevel level) {
		this.report = report;
		this.level = level;
	}

	public List<String> lines() {
		if (level == ProtocolLevel.OFF) {
			return List.of();
		}
		List<String> lines = new ArrayList<>();
		lines.add("Battle Protocol (" + level + ")");

		int headedRound = 0;
		String last = null;
		int repeats = 0;
		for (Volley volley : report.volleys()) {
			GroupState attacker = report.group(volley.attacker());
			for (Shot shot : volley.shots()) {
				if (!level.shows(shot.result())) {
					continue;
				}
				String line = line(attacker, report.group(shot.target()), shot);
				if (volley.round() == headedRound && line.equals(last)) {
					repeats++;
					continue;
				}
				flush(lines, last, repeats);
				if (volley.round() != headedRound) {
					// a round gets its heading only when something in it is shown
					headedRound = volley.round();
					lines.add("");
					lines.add("Round " + headedRound);
				}
				last = line;
				repeats = 1;
			}
		}
		flush(lines, last, repeats);
		return lines;
	}

	private static void flush(List<String> lines, String line, int repeats) {
		if (line != null) {
			lines.add(repeats > 1 ? line + "  (x" + repeats + ")" : line);
		}
	}

	private static String line(GroupState attacker, GroupState target, Shot shot) {
		return "%s %s fires on %s %s : %s".formatted(
				attacker.race(), attacker.design().name(),
				target.race(), target.design().name(),
				shot.result().label());
	}
}
