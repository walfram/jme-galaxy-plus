package galaxy.context;

import galaxy.Planet;
import galaxy.Race;
import galaxy.news.PlanetSettled;
import galaxy.production.CapitalProduction;

/**
 * A race settles a free planet. It makes capital until its owner orders something else.
 */
public final class NewColony {
	private final Planet planet;
	private final Race race;

	public NewColony(Planet planet, Race race) {
		this.planet = planet;
		this.race = race;
	}

	public void foundIn(GameContext game) {
		planet.changeOwner(race);
		game.productions().start(planet, race, new CapitalProduction(planet));
		game.news().add(new PlanetSettled(race, planet));
	}
}
