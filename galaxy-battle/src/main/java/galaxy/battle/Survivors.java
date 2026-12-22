package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;
import galaxy.ship.ShipGroup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The ship groups left after a battle: each group the report lists with ships left, resized to the
 * number left. Races with nothing left are not included.
 */
public final class Survivors {
	private final Map<Race, Collection<ShipGroup>> fleets;
	private final BattleReport report;

	public Survivors(Map<Race, Collection<ShipGroup>> fleets, BattleReport report) {
		this.fleets = fleets;
		this.report = report;
	}

	public Map<Race, Collection<ShipGroup>> value() {
		Map<String, Integer> left = new HashMap<>();
		for (GroupState state : report.groups()) {
			left.put(state.shipGroupId(), state.left());
		}

		Map<Race, Collection<ShipGroup>> survivors = new HashMap<>();
		fleets.forEach((race, groups) -> {
			List<ShipGroup> alive = new ArrayList<>();
			for (ShipGroup group : groups) {
				int count = left.getOrDefault(group.shipGroupId().value(), 0);
				if (count == group.groupSize()) {
					alive.add(group);
				} else if (count > 0) {
					alive.add(new ShipGroup(group, count));
				}
			}
			if (!alive.isEmpty()) {
				survivors.put(race, List.copyOf(alive));
			}
		});
		return Map.copyOf(survivors);
	}
}
