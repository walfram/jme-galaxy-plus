package galaxy.battle.app;

import galaxy.Race;
import galaxy.battle.BattleGenerator;
import galaxy.battle.report.BattleReport;
import galaxy.ship.ShipGroup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Builds the races and fleets a {@link BattleConfig} describes, fights the battle and turns the
 * report into text.
 */
public final class BattleSimulation {
	private final BattleConfig config;
	private final BattleReport report;

	public BattleSimulation(BattleConfig config) {
		this.config = config;

		Map<String, Race> races = new LinkedHashMap<>();
		for (String name : config.races()) {
			races.put(name, new Race(name));
		}
		races.forEach((name, race) -> config.peaceOf(name).forEach(other -> race.declarePeaceTo(races.get(other))));

		Map<Race, Collection<ShipGroup>> fleets = new LinkedHashMap<>();
		races.forEach((name, race) -> fleets.put(race, config.fleetOf(name).generate(race, config.fleetSeed(name))));

		this.report = new BattleGenerator(fleets, config.seed()).generate();
	}

	public BattleReport report() {
		return report;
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
