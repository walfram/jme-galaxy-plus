package galaxy.players;

import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.order.StartProduction;
import galaxy.production.CapitalProduction;
import galaxy.production.ResearchTechProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipType;

import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Decides what each planet works on: industry first, then some transports, and after that research and warships in turns.
 * The planet with the least effort builds new scouts first when there are none left.
 */
public final class Development implements Habit {
	private static final int PERIOD = 10;
	private static final int RESEARCH_TURNS = 4;
	private static final int TRANSPORTS = 4;

	private final Designs designs = new Designs();

	@Override
	public void act(GameContext game, Race race) {
		designs.defineIn(game, race);
		Surroundings surroundings = new Surroundings(game, race);
		boolean transportsNeeded = surroundings.ships(designs.transport()) < TRANSPORTS && surroundings.free().findAny().isPresent();

		Optional<Planet> scoutYard = scoutYard(surroundings);

		surroundings.own().toList().forEach(planet -> {
			if (scoutYard.filter(planet::equals).isPresent()) {
				build(game, race, planet, designs.scout());
			} else if (planet.industry().value() < planet.population().value() * 0.9) {
				start(game, race, planet, new CapitalProduction(planet));
			} else if (transportsNeeded) {
				build(game, race, planet, designs.transport());
			} else if (game.turn().number() % PERIOD < RESEARCH_TURNS) {
				start(game, race, planet, new ResearchTechProduction(planet, weakest(race)));
			} else {
				build(game, race, planet, designs.warship());
			}
		});
	}

	/**
	 * Empty if no scouts are needed. Even a small planet builds many of them in one turn.
	 */
	private Optional<Planet> scoutYard(Surroundings surroundings) {
		return surroundings.own().min(Comparator.comparingDouble(planet -> planet.effort().value()))
				.filter(planet -> surroundings.reserve(designs.scout()).isEmpty() && surroundings.nearest(planet, surroundings.unexplored()).findAny().isPresent());
	}

	private Tech weakest(Race race) {
		return Stream.of(Tech.ENGINES, Tech.WEAPONS, Tech.SHIELDS)
				.min(Comparator.comparingDouble(tech -> race.techLevels().level(tech).value()))
				.orElseThrow();
	}

	/**
	 * A planet already building the type goes on, so an unfinished ship isn't lost.
	 */
	private void build(GameContext game, Race race, Planet planet, ShipType type) {
		boolean building = game.productions().atPlanet(planet)
				.filter(production -> production instanceof ShipGroupBuildProduction build && build.builds(type))
				.isPresent();
		if (!building) {
			start(game, race, planet, new ShipGroupBuildProduction(planet, type, game.shipGroups()));
		}
	}

	private void start(GameContext game, Race race, Planet planet, Production production) {
		game.give(new StartProduction(race, planet, production));
	}
}
