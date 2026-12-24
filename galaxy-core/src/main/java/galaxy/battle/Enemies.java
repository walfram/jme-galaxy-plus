package galaxy.battle;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The races a race fires on, biggest fleet first, as in OpenGS.
 */
final class Enemies {
	private static final Comparator<BattleRace> BIGGEST_FLEET_FIRST =
			Comparator.comparingInt(BattleRace::fleetSize).reversed();

	private final BattleRace hunter;
	private final Collection<BattleRace> races;

	Enemies(BattleRace hunter, Collection<BattleRace> races) {
		this.hunter = hunter;
		this.races = races;
	}

	List<BattleRace> value() {
		return races.stream().filter(hunter::hunts).sorted(BIGGEST_FLEET_FIRST).toList();
	}
}
