package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.*;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.phase.StandardTurn;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;
import galaxy.state.*;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SplitShipGroupTest {

	private static final double PRECISION = 1e-9;

	private final Race race = new Race("Red");
	private final Planet home = Fixtures.developedPlanet(race);
	private final Planet away = new Planet(new Coordinates(31, 2), new Size(10.0), new Resources(1.0));
	private final TechLevels levels = new TechLevels(2.0, 0.0, 3.0, 4.0);
	private final ShipGroup group = freighters(new Colonists(50.0));
	private final ShipGroupId newId = new ShipGroupId("new");

	@Test
	void new_group_should_have_the_same_ships() {
		GameContext game = game(new InOrbit(group, home));
		ShipGroupId id = group.shipGroupId();

		split(game, 3);

		ShipGroup separated = separated(game);
		assertEquals(3, separated.groupSize());
		assertEquals(race, separated.owner());
		assertEquals(Fixtures.freighter(), separated.type());
		assertEquals(levels, separated.techLevels());
		assertEquals(7, group.groupSize());
		assertEquals(id, group.shipGroupId());
		assertEquals(levels, group.techLevels());
		assertEquals(List.of(group, separated), game.shipGroups().atPlanet(home));
	}

	@ParameterizedTest
	@MethodSource("cargoes")
	void each_ship_should_keep_its_cargo(Cargo cargo) {
		ShipGroup loaded = freighters(cargo);
		GameContext game = game(new InOrbit(loaded, home));
		double mass = loaded.mass();
		double speed = loaded.speed();
		double defence = loaded.defenceValue();

		new SplitShipGroup(race, loaded, 3, newId).applyTo(game);

		assertEquals(cargo.quantity() * 0.3, separated(game).cargo().quantity(), PRECISION);
		assertEquals(cargo.quantity() * 0.7, loaded.cargo().quantity(), PRECISION);
		for (ShipGroup part : List.of(loaded, separated(game))) {
			assertInstanceOf(cargo.getClass(), part.cargo());
			assertEquals(mass, part.mass(), PRECISION);
			assertEquals(speed, part.speed(), PRECISION);
			assertEquals(defence, part.defenceValue(), PRECISION);
		}
	}

	@Test
	void new_group_should_stay_in_upgrade() {
		GameContext game = game(new InUpgrade(group, home));

		split(game, 3);

		assertEquals(List.of(new InUpgrade(group, home), new InUpgrade(separated(game), home)), game.shipGroups().upgrading());
	}

	@Test
	void new_group_should_stay_launched() {
		GameContext game = game(new Launched(group, home, away));

		split(game, 3);

		assertEquals(List.of(new Launched(group, home, away), new Launched(separated(game), home, away)), game.shipGroups().launched());
	}

	@Test
	void new_group_should_stay_in_transfer() {
		GameContext game = game(new InTransfer(group, home, away));

		split(game, 3);

		assertEquals(List.of(new InTransfer(group, home, away), new InTransfer(separated(game), home, away)), game.shipGroups().transferring());
	}

	@Test
	void new_group_should_stay_in_hyperspace_and_arrive_together() {
		Coordinates halfway = new Coordinates(16, 2);
		GameContext game = game(new InHyperspace(group, home, away, halfway));

		// given as a player would, so that the turn doesn't join the groups again
		game.give(new SplitShipGroup(race, group, 3, newId));

		assertEquals(List.of(new InHyperspace(group, home, away, halfway), new InHyperspace(separated(game), home, away, halfway)), game.shipGroups().inHyperspace());

		new StandardTurn(new Random(1)).execute(game);

		assertEquals(List.of(group, separated(game)), game.shipGroups().atPlanet(away));
	}

	@Test
	void should_split_several_times() {
		GameContext game = game(new InOrbit(group, home));

		split(game, 5);
		new SplitShipGroup(race, separated(game), 4, new ShipGroupId("newer")).applyTo(game);

		assertEquals(List.of(5, 1, 4), game.shipGroups().atPlanet(home).stream().map(ShipGroup::groupSize).toList());
		assertEquals(50.0, game.shipGroups().atPlanet(home).stream().mapToDouble(part -> part.cargo().quantity()).sum(), PRECISION);
	}

	@Test
	void should_send_only_some_ships() {
		GameContext game = game(new InOrbit(group, home));

		split(game, 3);
		new SendShipGroup(race, separated(game), home, away).applyTo(game);

		assertEquals(List.of(group), game.shipGroups().atPlanet(home));
		assertEquals(separated(game), game.shipGroups().launched().getFirst().group());
	}

	@Test
	void should_upgrade_only_some_ships() {
		ShipGroup drones = new ShipGroup(race, Fixtures.drone(), 10);
		GameContext game = game(new InOrbit(drones, home));
		race.research(Tech.ENGINES, 1.0);

		new SplitShipGroup(race, drones, 3, newId).applyTo(game);
		new UpgradeShipGroup(race, separated(game), new HighestLevels()).applyTo(game);

		assertEquals(2.0, separated(game).techLevels().engines().value());
		assertEquals(1.0, drones.techLevels().engines().value());
		// 5 for each of the 3 drones
		assertEquals(1000.0 - 15.0, home.effort().value(), PRECISION);
	}

	@ParameterizedTest
	@ValueSource(ints = {-1, 0, 10, 11})
	void should_refuse_to_leave_a_group_without_ships(int ships) {
		assertRefused(game(new InOrbit(group, home)), new SplitShipGroup(race, group, ships, newId));
	}

	@Test
	void should_refuse_an_id_already_used() {
		assertRefused(game(new InOrbit(group, home)), new SplitShipGroup(race, group, 3, group.shipGroupId()));
	}

	@Test
	void should_refuse_a_group_of_another_race() {
		assertRefused(game(new InOrbit(group, home)), new SplitShipGroup(new Race("Blue"), group, 3, newId));
	}

	@Test
	void should_refuse_a_group_not_in_the_game() {
		GameContext game = Fixtures.context(new ShipGroups());

		assertThrows(IllegalStateException.class, () -> split(game, 3));

		assertEquals(10, group.groupSize());
		assertEquals(0, game.shipGroups().size());
	}

	private void assertRefused(GameContext game, Order order) {
		assertThrows(IllegalArgumentException.class, () -> order.applyTo(game));

		assertEquals(10, group.groupSize());
		assertEquals(50.0, group.cargo().quantity());
		assertEquals(1, game.shipGroups().size());
	}

	private static Stream<Cargo> cargoes() {
		return Stream.of(new Colonists(50.0), new Capital(50.0), new Materials(50.0), new EmptyCargo());
	}

	private void split(GameContext game, int ships) {
		new SplitShipGroup(race, group, ships, newId).applyTo(game);
	}

	private ShipGroup separated(GameContext game) {
		return game.shipGroups().findById(newId).orElseThrow();
	}

	private ShipGroup freighters(Cargo cargo) {
		return new ShipGroup(new ShipGroupId(), race, Fixtures.freighter(), 10, levels, cargo);
	}

	private GameContext game(ShipGroupState state) {
		Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();
		states.put(state.group(), state);
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home, away)), new ShipGroups(states), new Productions());
	}
}
