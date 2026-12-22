package galaxy.battle;

import galaxy.Race;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class BattleChecksTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");

	private final Map<Race, Collection<ShipGroup>> fleets = Map.of(
			red, new RandomSystemFleet(red).generateFleet(),
			green, new RandomSystemFleet(green).generateFleet()
	);

	@Test
	void test_max_offence_vs_min_defence() {
		List<Race> races = new ArrayList<>(fleets.keySet());
		for (Race attacker : races) {
			List<Race> others = new ArrayList<>(races);
			others.remove(attacker);

			for (Race defender : others) {
				double bestOffence = fleets.get(attacker).stream()
						.mapToDouble(group -> new BattleGroup(0, group).offence())
						.max().orElseThrow();
				double worstDefence = fleets.get(defender).stream()
						.mapToDouble(group -> new BattleGroup(0, group).defence())
						.min().orElseThrow();

				assertTrue(bestOffence + 1.0 >= worstDefence);
			}
		}
	}
}
