package galaxy.battle.report;

import java.util.List;

/**
 * One ship firing all its guns on its turn in a round. Ships in a group are identical, so the
 * volley names the group, not a single ship.
 *
 * @param round    the round, counted from 1
 * @param attacker index of the firing group in {@link BattleReport#groups()}
 * @param shots    the shots in the order they were fired; never empty
 */
public record Volley(int round, int attacker, List<Shot> shots) {
	public Volley {
		shots = List.copyOf(shots);
	}
}
