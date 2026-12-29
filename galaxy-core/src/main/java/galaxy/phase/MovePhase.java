package galaxy.phase;

import galaxy.context.GameContext;
import galaxy.Phase;
import galaxy.context.ShipGroups;
import galaxy.news.ShipsArrived;

/**
 * Moves every ship group in hyperspace by its speed, and notes those that arrive.
 */
public final class MovePhase implements Phase {
	@Override
	public void execute(GameContext context) {
		ShipGroups shipGroups = context.shipGroups();
		shipGroups.inHyperspace().forEach(state -> {
			shipGroups.move(state.group(), context.map());
			shipGroups.findPlanet(state.group()).ifPresent(planet -> context.news().add(new ShipsArrived(state.group(), planet)));
		});
	}
}
