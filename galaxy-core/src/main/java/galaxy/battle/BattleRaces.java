package galaxy.battle;

import galaxy.Race;
import galaxy.ship.ShipGroup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Every race present at a battle, sorted by race id, with its ship groups numbered for the report.
 * Groups without ships are left out.
 */
final class BattleRaces {
	private static final Comparator<Race> BY_ID = Comparator.comparing(race -> race.raceId().value());

	private final Map<Race, Collection<ShipGroup>> fleets;
	private final Hostility hostility;

	BattleRaces(Map<Race, Collection<ShipGroup>> fleets, Hostility hostility) {
		this.fleets = fleets;
		this.hostility = hostility;
	}

	List<BattleRace> value() {
		List<BattleRace> races = new ArrayList<>();
		int index = 0;
		for (Race race : fleets.keySet().stream().sorted(BY_ID).toList()) {
			List<BattleGroup> groups = new ArrayList<>();
			for (ShipGroup group : fleets.get(race)) {
				if (group.groupSize() <= 0) {
					continue;
				}
				if (!group.owner().equals(race)) {
					throw new IllegalArgumentException("Group %s is listed for %s but owned by %s".formatted(
							group.shipGroupId().value(), race.raceId().value(), group.owner().raceId().value()));
				}
				groups.add(new BattleGroup(index, group));
				index++;
			}
			races.add(new BattleRace(race, groups, hostility));
		}
		return List.copyOf(races);
	}
}
