package galaxy.battle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ship groups with the armed ones first, in the order OpenGS puts them.
 * <p>
 * Each armed group swaps places with the first unarmed one. This can reorder the unarmed groups, so a
 * plain sort would give different battles for the same seed.
 */
final class ArmedFirst {
	private final List<BattleGroup> groups;

	ArmedFirst(List<BattleGroup> groups) {
		this.groups = groups;
	}

	List<BattleGroup> value() {
		List<BattleGroup> ordered = new ArrayList<>(groups);
		int armed = 0;
		for (int i = 0; i < ordered.size(); i++) {
			if (ordered.get(i).armed()) {
				Collections.swap(ordered, armed, i);
				armed++;
			}
		}
		return List.copyOf(ordered);
	}
}
