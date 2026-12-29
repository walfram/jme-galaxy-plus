package galaxy.phase;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.news.RaceLeft;

import java.util.function.Consumer;
import java.util.random.RandomGenerator;

/**
 * A race leaves the game: its ships are gone, and nobody is left on its planets. Port of OpenGS's
 * {@code Race.quit}.
 */
final class Departure {
	private final Race race;
	private final GameContext game;

	Departure(Race race, GameContext game) {
		this.race = race;
		this.game = game;
	}

	void leave() {
		leave(Planet::clear);
	}

	/**
	 * For a race that stopped playing without a word: its planets blow up, so waiting for them pays less.
	 */
	void explode(RandomGenerator random) {
		leave(planet -> planet.explode(random));
	}

	private void leave(Consumer<Planet> end) {
		for (Planet planet : game.planets().ownedBy(race)) {
			end.accept(planet);
			game.productions().abandon(planet);
			game.routes().abandon(planet);
		}
		game.shipGroups().removeAllOf(race);
		game.races().remove(race);
		game.news().add(new RaceLeft(race));
	}
}
