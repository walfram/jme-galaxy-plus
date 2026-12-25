package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.ChangeAutoUnload;
import galaxy.planet.*;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;
import galaxy.state.InHyperspace;
import galaxy.state.InOrbit;
import galaxy.state.ShipGroupState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
		new UnloadPhase().execute(game);

		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(10.0, own.materials().quantity());
	}

	@Test
	void should_keep_cargo_unless_turned_on() {
		group.load(new Materials(10.0));
		GameContext game = game(new InOrbit(group, own));

		new UnloadPhase().execute(game);
		assertEquals(new Materials(10.0), group.cargo());

		game.give(new ChangeAutoUnload(race, true));
		game.give(new ChangeAutoUnload(race, false));
		new UnloadPhase().execute(game);
		assertEquals(new Materials(10.0), group.cargo());
	}

	@Test
	void should_keep_cargo_at_other_planets() {
		race.changeAutoUnload(true);
		group.load(new Colonists(10.0));

		new UnloadPhase().execute(game(new InOrbit(group, foreign)));
		new UnloadPhase().execute(game(new InOrbit(group, free)));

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

	private GameContext game(ShipGroupState state) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)), new Planets(List.of(own, foreign, free)),
				new ShipGroups(Map.of(group, state)), new Productions());
	}
}
