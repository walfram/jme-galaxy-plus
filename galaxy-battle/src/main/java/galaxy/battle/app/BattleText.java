package galaxy.battle.app;

import galaxy.battle.report.BattleReport;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A battle report as text: the statistics, the groups before and after, and the protocol.
 */
public final class BattleText {
	private final BattleConfig config;
	private final BattleReport report;

	/**
	 * @param config the config the battle was fought with
	 */
	public BattleText(BattleConfig config, BattleReport report) {
		this.config = config;
		this.report = report;
	}

	public List<String> lines() {
		Map<String, String> fleetNames = new LinkedHashMap<>();
		config.races().forEach(race -> fleetNames.put(race, config.fleetOf(race).name()));

		List<String> lines = new ArrayList<>();
		lines.add("Seed: " + config.seed());
		lines.add("Races: " + String.join(", ", config.races()));
		lines.add("");
		lines.addAll(new BattleStatistics(report, config.races(), fleetNames).lines());
		lines.add("");
		lines.add("Battle at Unidentified_Planet");
		lines.add("");
		lines.addAll(new BattleGroupTables(report, config.races()).lines());
		List<String> protocol = new BattleProtocol(report, config.protocol()).lines();
		if (!protocol.isEmpty()) {
			lines.add("");
			lines.addAll(protocol);
		}
		return lines;
	}
}
