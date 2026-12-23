package galaxy.battle.app;

import galaxy.Race;
import galaxy.battle.BattleGenerator;
import galaxy.battle.report.BattleReport;
import galaxy.ship.ShipGroup;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The battle a {@link BattleConfig} describes, between freshly built races and fleets.
 */
public final class BattleSimulation {
	private final BattleConfig config;

	public BattleSimulation(BattleConfig config) {
		this.config = config;
	}

	/**
	 * Builds the fleets and fights the battle. Fighting again gives the same battle.
	 */
	public BattleReport fight() {
		return new BattleGenerator(fleets(), config.seed()).generate();
	}

	private Map<Race, Collection<ShipGroup>> fleets() {
		Map<String, Race> races = new LinkedHashMap<>();
		for (String name : config.races()) {
			races.put(name, new Race(name));
		}
		races.forEach((name, race) -> config.peaceOf(name).forEach(other -> race.declarePeaceTo(races.get(other))));

		Map<Race, Collection<ShipGroup>> fleets = new LinkedHashMap<>();
		races.forEach((name, race) -> fleets.put(race, config.fleetOf(name).generate(race, config.fleetSeed(name))));
		return fleets;
	}
}
