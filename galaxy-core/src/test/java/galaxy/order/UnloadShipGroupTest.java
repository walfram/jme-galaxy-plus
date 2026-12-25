package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import galaxy.planet.Coordinates;
import galaxy.production.CapitalProduction;
import galaxy.ship.ShipGroup;
import galaxy.state.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Both owned planets have a population and industry of 1000, which is all they have room for. The free
 * one has nothing.
 */
class UnloadShipGroupTest {

	private static final double PRECISION = 1e-9;

	private final Race race = new Race("Red");
	private final Race other = new Race("Blue");
	private final Planet own = Fixtures.developedPlanet(race);
	private final Planet foreign = Fixtures.developedPlanet(other);
	private final Planet free = Fixtures.emptyPlanet();
	private final ShipGroup group = new ShipGroup(race, Fixtures.freighter(), 2);

	@Test
	void should_unload_every_kind_at_its_own_planet() {
		unloadAll(new Colonists(20.0), own);
		unloadAll(new Capital(21.0), own);
		unloadAll(new Materials(22.0), own);

		assertEquals(20.0, own.colonists().quantity(), PRECISION);
		assertEquals(21.0, own.capital().quantity(), PRECISION);
		assertEquals(22.0, own.materials().quantity(), PRECISION);
	}

	@Test
	void should_give_capital_and_materials_to_another_race() {
		unloadAll(new Capital(21.0), foreign);
		unloadAll(new Materials(22.0), foreign);

		assertEquals(21.0, foreign.capital().quantity(), PRECISION);
		assertEquals(22.0, foreign.materials().quantity(), PRECISION);
		assertEquals(Optional.of(other), foreign.owner());
	}

	@Test
	void should_refuse_colonists_at_a_planet_of_another_race() {
		group.load(new Colonists(20.0));

		assertRefused(IllegalStateException.class, game(new InOrbit(group, foreign)), new UnloadShipGroup(race, group));

		assertEquals(0.0, foreign.colonists().quantity());
	}

	@Test
	void capital_and_materials_should_not_settle_a_free_planet() {
		unloadAll(new Capital(21.0), free);
		unloadAll(new Materials(22.0), free);

		assertEquals(Optional.empty(), free.owner());
		assertEquals(21.0, free.capital().quantity(), PRECISION);
		assertEquals(22.0, free.materials().quantity(), PRECISION);
	}

	@Test
	void colonists_should_settle_a_free_planet() {
		group.load(new Colonists(20.0));
		GameContext game = game(new InOrbit(group, free));

		game.give(new UnloadShipGroup(race, group));

		assertEquals(Optional.of(race), free.owner());
		assertEquals(160.0, free.population().value(), PRECISION);
		assertInstanceOf(CapitalProduction.class, game.productions().atPlanet(free).orElseThrow());

		new StandardTurn(new Random(1)).execute(game);

		// 40 effort at 10 resources
		assertEquals(40.0 * 10.0 / 51.0, free.industry().value(), PRECISION);
		assertEquals(160.0 * 1.08, free.population().value(), PRECISION);
	}

	@Test
	void should_settle_a_wiped_out_planet_again() {
		group.load(new Colonists(20.0));
		foreign.bomb(1000.0);

		new UnloadShipGroup(race, group).applyTo(game(new InOrbit(group, foreign)));

		assertEquals(Optional.of(race), foreign.owner());
		assertEquals(160.0, foreign.population().value(), PRECISION);
		assertEquals(1000.0, foreign.materials().quantity(), PRECISION);
	}

	@Test
	void should_unload_part_of_the_cargo() {
		group.load(new Materials(20.0));

		new UnloadShipGroup(race, group, 5.0).applyTo(game(new InOrbit(group, own)));

		assertInstanceOf(Materials.class, group.cargo());
		assertEquals(15.0, group.cargo().quantity(), PRECISION);
		assertEquals(5.0, own.materials().quantity(), PRECISION);
	}

	@ParameterizedTest
	@ValueSource(doubles = {19.991, 20.0, 20.01})
	void should_unload_everything_if_the_difference_is_a_rounding_error(double quantity) {
		group.load(new Materials(20.0));

		new UnloadShipGroup(race, group, quantity).applyTo(game(new InOrbit(group, own)));

		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(20.0, own.materials().quantity(), PRECISION);
	}

	@ParameterizedTest
	@ValueSource(doubles = {-1.0, 0.0, 0.019, 20.02})
	void should_refuse_too_little_or_too_much(double quantity) {
		group.load(new Materials(20.0));

		assertRefused(IllegalArgumentException.class, game(new InOrbit(group, own)), new UnloadShipGroup(race, group, quantity));
	}

	@Test
	void should_unload_in_upgrade_and_before_leaving() {
		group.load(new Materials(20.0));
		double loadedSpeed = group.speed();

		new UnloadShipGroup(race, group, 5.0).applyTo(game(new InUpgrade(group, own)));
		new UnloadShipGroup(race, group).applyTo(game(new Launched(group, own, foreign)));

		assertEquals(20.0, own.materials().quantity(), PRECISION);
		assertEquals(0.0, foreign.materials().quantity());
		assertTrue(group.speed() > loadedSpeed);
	}

	@Test
	void should_refuse_a_group_that_is_away_or_changing_owner() {
		group.load(new Materials(20.0));
		Order order = new UnloadShipGroup(race, group);

		assertRefused(IllegalStateException.class, game(new InHyperspace(group, own, foreign, new Coordinates(5, 5))), order);
		assertRefused(IllegalStateException.class, game(new InTransfer(group, own, foreign)), order);
	}

	@Test
	void should_refuse_a_group_of_another_race() {
		group.load(new Materials(20.0));

		assertRefused(IllegalArgumentException.class, game(new InOrbit(group, own)), new UnloadShipGroup(other, group));
	}

	@Test
	void should_refuse_a_group_without_cargo() {
		Order order = new UnloadShipGroup(race, group);

		assertThrows(IllegalStateException.class, () -> order.applyTo(game(new InOrbit(group, free))));

		assertEquals(Optional.empty(), free.owner());
	}

	@Test
	void refused_amount_should_not_settle_the_planet() {
		group.load(new Colonists(20.0));
		GameContext game = game(new InOrbit(group, free));

		assertRefused(IllegalArgumentException.class, game, new UnloadShipGroup(race, group, 21.0));

		assertEquals(Optional.empty(), free.owner());
		assertEquals(Optional.empty(), game.productions().atPlanet(free));
	}

	private void unloadAll(Cargo cargo, Planet planet) {
		group.load(cargo);

		new UnloadShipGroup(race, group).applyTo(game(new InOrbit(group, planet)));

		assertEquals(new EmptyCargo(), group.cargo());
	}

	private void assertRefused(Class<? extends Exception> expected, GameContext game, Order order) {
		Cargo before = group.cargo();

		assertThrows(expected, () -> order.applyTo(game));

		assertEquals(before, group.cargo());
		assertEquals(0.0, own.materials().quantity());
	}

	private GameContext game(ShipGroupState state) {
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race, other)), new Planets(List.of(own, foreign, free)),
				new ShipGroups(Map.of(group, state)), new Productions());
	}
}
