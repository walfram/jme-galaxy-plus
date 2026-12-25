package generator;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.context.TurnCounter;
import galaxy.context.Victory;
import galaxy.production.CapitalProduction;
import galaxy.victory.VictoryCondition;

import java.util.List;

/**
 * A game about to start on a generated map. Each race gets a homeworld with its daughter worlds, all making
 * capital. As in OpenGS, a race starts without ships or ship types, and at war with every other race.
 */
public final class NewGame {
	private final List<String> raceNames;
	private final GeneratedPlanets generated;
	private final VictoryCondition victory;

	/**
	 * @param raceNames one name per homeworld; the first race gets the first homeworld, and so on
	 * @param victory   how the game is won; saved with it
	 */
	public NewGame(List<String> raceNames, GeneratedPlanets generated, VictoryCondition victory) {
		this.raceNames = List.copyOf(raceNames);
		this.generated = generated;
		this.victory = victory;
	}

	/**
	 * Hands the planets over to the races, so only one game can be started from the same generated planets.
	 *
	 * @throws IllegalArgumentException if a race is named twice, or there isn't one race per homeworld
	 * @throws IllegalStateException if a planet already has an owner
	 */
	public GameContext start() {
		List<Race> races = raceNames.stream().map(Race::new).toList();
		List<List<Planet>> homeworlds = generated.homeworlds();
		GameContext game = new GameContext(generated.map(), new Races(races), new Planets(generated.allPlanets()),
				new ShipGroups(), new Productions(), new TurnCounter(), new Victory(victory));

		if (races.size() != homeworlds.size()) {
			throw new IllegalArgumentException("The map has %d homeworlds, but there are %d races".formatted(homeworlds.size(), races.size()));
		}
		generated.allPlanets().stream().filter(planet -> planet.owner().isPresent()).findFirst().ifPresent(planet -> {
			throw new IllegalStateException("Planet %s already has an owner, generate a new map".formatted(planet.planetId().value()));
		});

		for (int i = 0; i < races.size(); i++) {
			for (Planet planet : homeworlds.get(i)) {
				planet.changeOwner(races.get(i));
				game.productions().start(planet, races.get(i), new CapitalProduction(planet));
			}
		}
		return game;
	}
}
