package galaxy.battle.fleet;

import galaxy.Race;
import galaxy.battle.BattleGenerator;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.Shot;
import galaxy.battle.report.Volley;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins down whole battles for fixed seeds, so that restructuring the code can't change a battle
 * unnoticed. A failure means the random numbers are used in a different order, or a rule changed.
 * These battles were compared with OpenGS's {@code StandartBattleGenerator} and matched shot by shot.
 */
class BattleRegressionTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race blue = new Race("Blue");
	private final Race yellow = new Race("Yellow");

	@ParameterizedTest
	@CsvSource({
			"1, 1, 708, 42079, -494553555",
			"2, 1, 704, 42138, 1152057594",
			"1337, 1, 693, 40863, 520115062"
	})
	void battle_does_not_change(long seed, int rounds, int volleys, long shots, int fingerprint) {
		red.declarePeaceTo(blue);
		blue.declarePeaceTo(red);
		Map<Race, Collection<ShipGroup>> fleets = Map.of(
				red, Fleets.system(red),
				green, Fleets.system(green),
				blue, Fleets.system(blue),
				yellow, Fleets.drones(yellow)
		);

		BattleReport report = new BattleGenerator(fleets, seed).generate();

		assertEquals(
				List.of((long) rounds, (long) volleys, shots, (long) fingerprint),
				List.of((long) report.rounds(), (long) report.volleys().size(), report.shotsTotal(), (long) fingerprint(report))
		);
	}

	/**
	 * Depends on who fired at whom, in which order, and on every result.
	 */
	private int fingerprint(BattleReport report) {
		int result = 1;
		for (Volley volley : report.volleys()) {
			result = 31 * result + volley.round();
			result = 31 * result + volley.attacker();
			for (Shot shot : volley.shots()) {
				result = 31 * result + shot.target();
				result = 31 * result + shot.result().ordinal();
			}
		}
		return result;
	}

}
