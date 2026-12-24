package galaxy.phase;

import galaxy.Phase;
import galaxy.battle.BattleGenerator;
import galaxy.battle.Hostility;
import galaxy.battle.report.BattleReport;
import galaxy.battle.report.GroupState;
import galaxy.context.GameContext;
import galaxy.context.PlanetBattle;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;

import java.util.random.RandomGenerator;

/**
 * Fights a battle at every planet where enemies are in orbit, as OpenGS's {@code FightPhase} does.
 * Destroyed ships are gone afterwards, and the battle is added to {@link GameContext#battles()}.
 * Launched groups have already left, so they don't fight.
 */
public final class CombatPhase implements Phase {

	private final RandomGenerator random;

	/**
	 * @param random gives each battle its seed
	 */
	public CombatPhase(RandomGenerator random) {
		this.random = random;
	}

	@Override
	public void execute(GameContext context) {
		new FleetsInOrbit(context.shipGroups()).value().forEach((planet, fleets) -> {
			Hostility hostility = (race, other) -> race.atWarWith(other, planet);
			BattleReport report = new BattleGenerator(fleets, random.nextLong(), hostility).generate();
			if (report.fought()) {
				removeLosses(report, context.shipGroups());
				context.battles().add(new PlanetBattle(planet, report));
			}
		});
	}

	private void removeLosses(BattleReport report, ShipGroups shipGroups) {
		for (GroupState state : report.groups()) {
			if (state.lost() > 0) {
				ShipGroup group = shipGroups.findById(new ShipGroupId(state.shipGroupId())).orElseThrow(
						() -> new IllegalStateException("Unknown ship group %s in battle".formatted(state.shipGroupId())));
				shipGroups.lose(group, state.lost());
			}
		}
	}
}
