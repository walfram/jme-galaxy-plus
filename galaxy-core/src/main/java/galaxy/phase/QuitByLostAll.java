package galaxy.phase;

import galaxy.Phase;
import galaxy.Race;
import galaxy.context.GameContext;

/**
 * Races without a planet and without a ship leave the game. A single ship, even in hyperspace, is enough to
 * stay: it could still settle a planet. Port of OpenGS's {@code QuitByLostAllPhase}.
 */
public final class QuitByLostAll implements Phase {
	@Override
	public void execute(GameContext context) {
		for (Race race : context.races().playing()) {
			if (context.planets().ownedBy(race).isEmpty() && !context.shipGroups().containsAnyOf(race)) {
				new Departure(race, context).leave();
			}
		}
	}
}
