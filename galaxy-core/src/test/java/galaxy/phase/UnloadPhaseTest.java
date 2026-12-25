package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Capital;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.Route;
import galaxy.context.ShipGroups;
import galaxy.order.ChangeAutoUnload;
import galaxy.planet.*;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;
import galaxy.state.InHyperspace;
import galaxy.state.InOrbit;
import galaxy.state.ShipGroupState;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UnloadPhaseTest {

	private final Race race = new Race("Red");
	private final Race other = new Race("Blue");
	private final Planet own = Fixtures.developedPlanet(race);
	private final Planet foreign = Fixtures.developedPlanet(other);
	private final Planet free = Fixtures.emptyPlanet();
	private final ShipGroup group = new ShipGroup(race, Fixtures.freighter());

	@Test
	void should_unload_at_own_planets_if_turned_on() {
		group.load(new Materials(10.0));
		GameContext game = game(new InOrbit(group, own));

		game.give(new ChangeAutoUnload(race, true));
		new UnloadPhase(new Random(1)).execute(game);

		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(10.0, own.materials().quantity());
	}

	@Test
	void should_keep_cargo_unless_turned_on() {
		group.load(new Materials(10.0));
		GameContext game = game(new InOrbit(group, own));

		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new Materials(10.0), group.cargo());

		game.give(new ChangeAutoUnload(race, true));
		game.give(new ChangeAutoUnload(race, false));
		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new Materials(10.0), group.cargo());
	}

	@Test
	void should_keep_cargo_at_other_planets() {
		race.changeAutoUnload(true);
		group.load(new Colonists(10.0));

		new UnloadPhase(new Random(1)).execute(game(new InOrbit(group, foreign)));
		new UnloadPhase(new Random(1)).execute(game(new InOrbit(group, free)));

		assertEquals(new Colonists(10.0), group.cargo());
		assertEquals(Optional.empty(), free.owner());
	}

	@Test
	void should_unload_on_arrival_but_after_production() {
		race.changeAutoUnload(true);
		group.load(new Materials(10.0));
		GameContext game = game(new InHyperspace(group, foreign, own, new Coordinates(3, 2)));
		game.productions().start(own, race, new CapitalProduction(own));

		new StandardTurn(new Random(1)).execute(game);

		assertEquals(new EmptyCargo(), group.cargo());
		// production would have used them up
		assertEquals(10.0, own.materials().quantity());
	}

	@Test
	void should_unload_at_the_end_of_a_route_even_if_turned_off() {
		group.load(new Materials(10.0));
		GameContext game = game(new InOrbit(group, foreign));
		game.routes().set(new Route(own, new Capital(), foreign));
		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new Materials(10.0), group.cargo());

		game.routes().set(new Route(own, new Materials(), foreign));
		new UnloadPhase(new Random(1)).execute(game);
		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(10.0, foreign.materials().quantity());
	}

	@Test
	void should_settle_a_free_planet_at_the_end_of_a_route() {
		group.load(new Colonists(10.0));
		GameContext game = game(new InOrbit(group, free));
		game.routes().set(new Route(own, new Colonists(), free));

		new UnloadPhase(new Random(1)).execute(game);

		assertEquals(Optional.of(race), free.owner());
		assertEquals(80.0, free.population().value());
		assertInstanceOf(CapitalProduction.class, game.productions().atPlanet(free).orElseThrow());
	}

	@Test
	void should_keep_colonists_on_board_at_planets_of_others() {
		group.load(new Colonists(10.0));
		GameContext game = game(new InOrbit(group, foreign));
		game.routes().set(new Route(own, new Colonists(), foreign));

		new UnloadPhase(new Random(1)).execute(game);

		assertEquals(new Colonists(10.0), group.cargo());
		assertEquals(Optional.of(other), foreign.owner());
	}

	@Test
	void race_with_the_most_colonists_should_settle() {
		// Blue has the largest group, but Red brings more in all
		ShipGroup blue = colonists(other, 12.0);
		ShipGroup first = colonists(race, 7.0);
		ShipGroup second = colonists(race, 6.0);

		new UnloadPhase(new Random(1)).execute(contested(blue, first, second));

		assertEquals(Optional.of(race), free.owner());
		assertEquals(104.0, free.population().value());
		assertEquals(new Colonists(12.0), blue.cargo());
		assertEquals(new EmptyCargo(), first.cargo());
		assertEquals(new EmptyCargo(), second.cargo());
	}

	@Test
	void tie_should_be_decided_by_the_seed() {
		Set<Race> winners = new HashSet<>();
		// neighbouring seeds start with nearly the same numbers
		for (long seed : new Random(1).longs(20).toArray()) {
			Race winner = winnerOfTie(seed);
			assertEquals(winner, winnerOfTie(seed));
			winners.add(winner);
		}
		assertEquals(Set.of(race, other), winners);
	}

	private Race winnerOfTie(long seed) {
		new UnloadPhase(new Random(seed)).execute(contested(colonists(race, 5.0), colonists(other, 5.0)));
		Race winner = free.owner().orElseThrow();
		free.clear();
		return winner;
	}

	private ShipGroup colonists(Race owner, double quantity) {
		ShipGroup ships = new ShipGroup(owner, Fixtures.freighter());
		ships.load(new Colonists(quantity));
		return ships;
	}

	/**
	 * All groups are at the free planet, to which both races have a route.
	 */
	private GameContext contested(ShipGroup... groups) {
		ShipGroups orbiting = new ShipGroups();
		for (ShipGroup ships : groups) {
			orbiting.orbit(ships, free);
		}
		GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)), new Planets(List.of(own, foreign, free)),
				orbiting, new Productions());
		game.routes().set(new Route(own, new Colonists(), free));
		game.routes().set(new Route(foreign, new Colonists(), free));
		return game;
	}

	private GameContext game(ShipGroupState state) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)), new Planets(List.of(own, foreign, free)),
				new ShipGroups(Map.of(group, state)), new Productions());
	}
}
