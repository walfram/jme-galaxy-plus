package generator;

import galaxy.Diplomacy;
import galaxy.Phase;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.order.DefineShipType;
import galaxy.order.SendShipGroup;
import galaxy.order.StartProduction;
import galaxy.order.VoteFor;
import galaxy.phase.StandardTurn;
import galaxy.production.CapitalProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.*;
import galaxy.victory.AllianceVictory;
import galaxy.victory.RequiredShare;
import galaxy.victory.VictoryCondition;
import generator.classic.ClassicGeneratedPlanets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NewGameTest {

	private final GeneratedPlanets map = new ClassicGeneratedPlanets(3, 10, 1337);
	private final VictoryCondition victory = new AllianceVictory(new RequiredShare(2.0 / 3.0));
	private final Phase turn = new StandardTurn();

	@Test
	void should_give_each_race_a_homeworld_with_its_daughter_worlds() {
		GameContext game = start();

		assertEquals(0, game.turn().number());
		assertSame(map.map(), game.map());
		assertEquals(30, game.planets().size());
		List<String> names = List.of("Red", "Green", "Blue");
		for (int i = 0; i < names.size(); i++) {
			List<Planet> owned = game.planets().ownedBy(game.races().raceById(names.get(i)));
			assertEquals(3, owned.size());
			assertTrue(owned.containsAll(map.homeworlds().get(i)));
		}
	}

	@Test
	void should_make_capital_on_owned_planets_only() {
		GameContext game = start();

		for (Planet planet : map.allPlanets()) {
			assertEquals(planet.owner().isPresent(), game.productions().atPlanet(planet).filter(CapitalProduction.class::isInstance).isPresent());
		}
	}

	@Test
	void races_should_start_with_basic_technology_at_war_and_without_ships() {
		GameContext game = start();
		Race red = game.races().raceById("Red");
		Race green = game.races().raceById("Green");

		assertEquals(new TechLevels(), red.techLevels());
		assertEquals(0, red.shipTypes().size());
		assertEquals(Diplomacy.WAR, red.statusWith(green));
		assertEquals(Diplomacy.WAR, green.statusWith(red));
		assertEquals(0, game.shipGroups().size());
	}

	@Test
	void should_need_one_race_per_homeworld() {
		shouldRefuse(List.of("Red", "Green"));
		shouldRefuse(List.of("Red", "Green", "Blue", "Yellow"));
	}

	@Test
	void should_not_accept_a_name_twice() {
		shouldRefuse(List.of("Red", "Green", "Red"));
	}

	@Test
	void should_start_only_one_game_on_the_same_planets() {
		GameContext game = start();

		assertThrows(IllegalStateException.class, () -> new NewGame(List.of("A", "B", "C"), map, victory).start());
		assertEquals(3, game.planets().ownedBy(game.races().raceById("Red")).size());
	}

	@Test
	void should_pile_up_capital_until_other_orders_are_given() {
		GameContext game = start();
		Planet home = map.homeworlds().getFirst().getFirst();

		turn.execute(game);
		assertEquals(1, game.turn().number());
		double afterOneTurn = home.capital().quantity();
		for (int i = 0; i < 4; i++) {
			turn.execute(game);
		}

		assertTrue(afterOneTurn > 0.0);
		assertEquals(5 * afterOneTurn, home.capital().quantity(), 1e-6);
		assertEquals(1000.0, home.population().value(), 1e-9);
	}

	/**
	 * On the first turn, players usually design their ship types and start to build one.
	 */
	@Test
	void should_play_a_typical_opening() {
		GameContext game = start();
		Race red = game.races().raceById("Red");
		Planet home = map.homeworlds().getFirst().getFirst();
		Planet daughter = map.homeworlds().getFirst().get(1);
		ShipType scout = new ShipType("Scout", new Engines(1.0), new Weapons(), new Shields(), new CargoBay());

		game.give(new DefineShipType(red, scout));
		game.give(new DefineShipType(red, new ShipType("Hauler", new Engines(2.0), new Weapons(), new Shields(), new CargoBay(1.0))));
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, scout, game.shipGroups())));
		turn.execute(game);

		ShipGroup scouts = game.shipGroups().atPlanet(home).getFirst();
		assertTrue(new SendingRange(red, game.planets(), game.map()).covers(daughter));
		game.give(new SendShipGroup(red, scouts, home, daughter));
		turn.execute(game);

		assertTrue(game.shipGroups().atPlanet(daughter).contains(scouts));
	}

	@Test
	void should_be_won_by_the_given_condition() {
		GameContext game = start();
		Race red = game.races().raceById("Red");
		Race green = game.races().raceById("Green");
		Race blue = game.races().raceById("Blue");

		game.give(new VoteFor(red, green));
		game.give(new VoteFor(green, red));
		turn.execute(game);
		// two of three equal races have exactly two thirds, which is not more
		assertFalse(game.victory().isOver());

		game.give(new VoteFor(green, blue));
		game.give(new VoteFor(blue, red));
		turn.execute(game);
		assertEquals(3, game.victory().winners().size());
	}

	private void shouldRefuse(List<String> names) {
		assertThrows(IllegalArgumentException.class, () -> new NewGame(names, map, victory).start());
		assertTrue(map.allPlanets().stream().allMatch(planet -> planet.owner().isEmpty()));
	}

	private GameContext start() {
		return new NewGame(List.of("Red", "Green", "Blue"), map, victory).start();
	}
}
