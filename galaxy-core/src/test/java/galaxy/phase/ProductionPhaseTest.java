package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.StartProduction;
import galaxy.planet.*;
import galaxy.production.CapitalProduction;
import galaxy.production.ResearchTechProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipGroup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProductionPhaseTest {

	private final Race race = new Race("test");

	@Test
	void should_build_ships_and_grow_population_in_one_turn() {
		race.shipTypes().add(Fixtures.drone());
		Planet planet = halfPopulatedPlanet();
		planet.changeOwner(race);
		GameContext game = game(planet);
		new StartProduction(race, planet, new ShipGroupBuildProduction(planet, Fixtures.drone(), game.shipGroups())).applyTo(game);

		new StandardTurn().execute(game);

		// effort 500 at 10 resources makes 49.5 mass; growth in the same turn must not add to it
		assertEquals(49, game.shipGroups().atPlanet(planet).getFirst().groupSize());
		assertEquals(540.0, planet.population().value(), 1e-9);
	}

	@Test
	void should_not_use_research_of_the_same_turn_for_ships() {
		race.shipTypes().add(Fixtures.drone());
		Planet laboratory = Fixtures.developedPlanet(race);
		Planet shipyard = Fixtures.developedPlanet(race);
		GameContext game = game(laboratory, shipyard);
		new StartProduction(race, laboratory, new ResearchTechProduction(laboratory, Tech.ENGINES)).applyTo(game);
		new StartProduction(race, shipyard, new ShipGroupBuildProduction(shipyard, Fixtures.drone(), game.shipGroups())).applyTo(game);

		new ProductionPhase().execute(game);

		ShipGroup drones = game.shipGroups().atPlanet(shipyard).getFirst();
		assertEquals(1.0, drones.techLevels().engines().value());
		assertEquals(1.2, race.techLevels().engines().value(), 1e-9);
	}

	@Test
	void should_grow_population_without_a_production() {
		Planet planet = halfPopulatedPlanet();
		planet.changeOwner(race);

		new ProductionPhase().execute(game(planet));

		assertEquals(540.0, planet.population().value(), 1e-9);
	}

	@Test
	void should_skip_planets_without_an_owner() {
		Planet planet = halfPopulatedPlanet();
		GameContext game = new GameContext(
				new GalaxyMap(1000.0),
				new Races(List.of(race)),
				new Planets(List.of(planet)),
				new ShipGroups(),
				new Productions(Map.of(planet, new CapitalProduction(planet)))
		);

		new ProductionPhase().execute(game);

		assertEquals(500.0, planet.population().value());
		assertEquals(0.0, planet.capital().quantity());
	}

	/**
	 * A free planet of size 1000 with population and industry of 500, so its effort is 500.
	 */
	private Planet halfPopulatedPlanet() {
		return new Planet(new Coordinates(1, 2), new Size(1000.0), new Resources(10.0), new PopulationOf(500.0), new IndustryOf(500.0));
	}

	private GameContext game(Planet... planets) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(planets)), new ShipGroups(), new Productions());
	}

}
