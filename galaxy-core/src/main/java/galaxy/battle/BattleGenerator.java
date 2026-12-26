package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.Volley;
import galaxy.ship.ShipGroup;
import org.slf4j.Logger;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.slf4j.LoggerFactory.getLogger;

/**
 * Fights one battle between the given fleets and reports what happened. The rules are those of
 * OpenGS's {@code objects.battle.StandartBattleGenerator}, without its filters (capture, splinters,
 * containers).
 * <p>
 * The battle runs in rounds. At the start of each round every surviving armed ship is reloaded;
 * ships then fire in random order, all races mixed, until each has fired once. A ship fires all its
 * guns, each at a random enemy ship. A ship that can no longer hurt any enemy stops firing for good.
 * The battle ends when a round starts with no ship left to fire.
 * <p>
 * The same fleets and seed always give the same battle. The order of the groups within a fleet matters:
 * another order gives another battle, as in OpenGS. Random numbers come from
 * {@link java.util.Random} and are used in the same order as in OpenGS, so battles can be compared
 * with OpenGS's {@code BatSim}.
 */
public final class BattleGenerator {
	private static final Logger logger = getLogger(BattleGenerator.class);

	private final Map<Race, List<ShipGroup>> fleets;
	private final long seed;
	private final Hostility hostility;

	/**
	 * A battle away from any planet.
	 */
	public BattleGenerator(Map<Race, List<ShipGroup>> fleets, long seed) {
		this(fleets, seed, Race::atWarWith);
	}

	public BattleGenerator(Map<Race, List<ShipGroup>> fleets, long seed, Hostility hostility) {
		this.fleets = fleets;
		this.seed = seed;
		this.hostility = hostility;
	}

	/**
	 * Fights the battle. The fleets themselves are not changed; use {@link Survivors} to get what is left.
	 *
	 * @return the report; it has 0 rounds when no battle took place, because nobody could hurt anybody
	 */
	public BattleReport generate() {
		List<BattleRace> races = new BattleRaces(fleets, hostility).value();
		List<BattleRace> involved = new InvolvedRaces(races).value();
		logger.info("Battle: {} races present, {} fighting", races.size(), involved.size());

		List<Volley> volleys = new BattleRounds(involved, new Random(seed)).volleys();
		logger.info("Battle finished after {} volleys", volleys.size());

		return new BattleOutcome(seed, races, involved, volleys).report();
	}
}
