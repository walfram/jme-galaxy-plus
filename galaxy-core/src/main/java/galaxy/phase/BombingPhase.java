package galaxy.phase;

import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.bombing.Bombing;
import galaxy.bombing.BombingResult;
import galaxy.bombing.PlanetCondition;
import galaxy.context.GameContext;

import java.util.List;

/**
 * Bombs every planet that has armed enemies of its owner in orbit, as OpenGS's {@code BombPhase} does.
 * Nobody has to order it, and ships of the owner that survived the battle don't prevent it.
 */
public final class BombingPhase implements Phase {
	@Override
	public void execute(GameContext context) {
		new BombersInOrbit(context.shipGroups()).value().forEach((planet, bombers) -> bomb(planet, bombers, context));
	}

	/**
	 * The races bomb one after another, until nobody is left on the planet.
	 */
	private void bomb(Planet planet, List<Bomber> bombers, GameContext context) {
		Race owner = planet.owner().orElseThrow();
		for (Bomber bomber : bombers) {
			PlanetCondition before = new PlanetCondition(planet);
			BombingResult result = planet.bomb(bomber.damage());
			context.bombings().add(new Bombing(planet, owner, bomber.race(), bomber.damage(), before, new PlanetCondition(planet), result));
			if (result == BombingResult.WIPED) {
				context.productions().abandon(planet);
				context.routes().abandon(planet);
				return;
			}
		}
	}
}
