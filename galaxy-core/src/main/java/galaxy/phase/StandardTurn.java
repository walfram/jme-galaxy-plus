package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

public final class StandardTurn implements Phase {

	private final List<Phase> phases;

	public StandardTurn() {
		this(new Random());
	}

	/**
	 * @param random decides the battles, what is left of exploding planets and who settles a planet that several races reach with equally many colonists; the same game and seed always give the same turn
	 */
	public StandardTurn(RandomGenerator random) {
		this(
				List.of(
						new CountTurn(),
						new ClearReports(),
						new QuitBySleep(random),
						new QuitByLostAll(),
						new ShipTransfer(),
						new JoinShipGroups(),
						new CombatPhase(random),
						new LoadCargo(),
						new SendShipGroupsPhase(),
						new MovePhase(),
						new JoinShipGroups(),
						new CombatPhase(random),
						new BombingPhase(),
						new EndUpgradePhase(),
						new ProductionPhase(),
						new UnloadPhase(random),
						new JoinShipGroups(),
						new VictoryCheck(),
						new ForgetOrders(),
						new PublishNews()
				)
		);
	}

	public StandardTurn(List<Phase> phases) {
		this.phases = phases;
	}

	/**
	 * @throws IllegalStateException if the game is over
	 */
	@Override
	public void execute(GameContext context) {
		if (context.victory().isOver()) {
			throw new IllegalStateException("The game is over");
		}
		for (Phase phase : phases) {
			phase.execute(context);
		}
	}
}
