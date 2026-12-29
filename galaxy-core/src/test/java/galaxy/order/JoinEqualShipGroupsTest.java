package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.*;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.planet.Coordinates;
import galaxy.planet.Resources;
import galaxy.planet.Size;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.state.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class JoinEqualShipGroupsTest {

	private static final double PRECISION = 1e-9;
	private static final Planet HOME = Fixtures.emptyPlanet();
	private static final Planet AWAY = Fixtures.emptyPlanet();
	private static final Coordinates HALFWAY = new Coordinates(16, 2);

	private final Race race = new Race("Red");

	@ParameterizedTest
	@MethodSource("states")
	void equal_groups_should_become_one(Function<ShipGroup, ShipGroupState> state) {
		ShipGroup first = freighters(2, new Colonists(6.0));
		ShipGroup second = freighters(3, new Colonists(9.0));
		ShipGroup third = freighters(5, new Colonists(15.0));
		ShipGroupId id = first.shipGroupId();
		GameContext game = game(state.apply(first), state.apply(second), state.apply(third));

		join(game);

		assertEquals(List.of(first), groups(game));
		assertEquals(id, first.shipGroupId());
		assertEquals(10, first.groupSize());
		assertEquals(30.0, first.cargo().quantity(), PRECISION);
	}

	@Test
	void should_join_the_earliest_and_keep_the_order() {
		ShipGroup empty = freighters(1, new EmptyCargo());
		ShipGroup loaded = freighters(1, new Materials(5.0));
		ShipGroup alsoLoaded = freighters(2, new Materials(10.0));
		ShipGroup alsoEmpty = freighters(4, new EmptyCargo());
		GameContext game = game(orbiting(empty), orbiting(loaded), orbiting(alsoLoaded), orbiting(alsoEmpty));

		join(game);

		assertEquals(List.of(empty, loaded), groups(game));
		assertEquals(5, empty.groupSize());
		assertEquals(3, loaded.groupSize());
	}

	@Test
	void should_join_only_groups_of_the_race() {
		Race other = new Race("Blue");
		ShipGroup own = freighters(1, new EmptyCargo());
		ShipGroup foreign = new ShipGroup(other, Fixtures.freighter(), 1);
		ShipGroup alsoForeign = new ShipGroup(other, Fixtures.freighter(), 1);

		GameContext game = game(orbiting(own), orbiting(foreign), orbiting(alsoForeign));
		join(game);

		assertEquals(List.of(own, foreign, alsoForeign), groups(game));
	}

	@Test
	void should_not_join_different_ships() {
		TechLevels levels = new TechLevels();
		assertApart(
				orbiting(group(Fixtures.freighter(), levels, new Colonists(5.0))),
				orbiting(group(Fixtures.megaFreighter(), levels, new Colonists(5.0))),
				orbiting(group(Fixtures.freighter(), new TechLevels(1.01, 1.0, 1.0, 1.0), new Colonists(5.0))),
				orbiting(group(Fixtures.freighter(), new TechLevels(1.0, 1.0, 1.0, 1.01), new Colonists(5.0))),
				orbiting(group(Fixtures.freighter(), levels, new Materials(5.0))),
				orbiting(group(Fixtures.freighter(), levels, new Capital(5.0))),
				orbiting(group(Fixtures.freighter(), levels, new Colonists(5.01))),
				orbiting(group(Fixtures.freighter(), levels, new EmptyCargo()))
		);
	}

	@Test
	void should_not_join_groups_in_different_places() {
		assertApart(
				new InOrbit(freighter(), HOME),
				new InOrbit(freighter(), AWAY),
				new InUpgrade(freighter(), HOME),
				new Launched(freighter(), HOME, AWAY),
				new Launched(freighter(), AWAY, HOME),
				new InTransfer(freighter(), HOME, AWAY),
				new InHyperspace(freighter(), HOME, AWAY, HALFWAY),
				new InHyperspace(freighter(), AWAY, HOME, HALFWAY),
				new InHyperspace(freighter(), HOME, AWAY, new Coordinates(16.01, 2))
		);
	}

	@Test
	void should_undo_a_split() {
		// a tenth of a ship's cargo has no exact value, so the parts can differ by a rounding error
		for (int ships = 2; ships < 60; ships++) {
			for (int leaving = 1; leaving < ships; leaving++) {
				ShipGroup group = freighters(ships, new Colonists(ships * 0.1 * leaving / 7));
				double quantity = group.cargo().quantity();
				GameContext game = game(orbiting(group));

				new SplitShipGroup(race, group, leaving, new ShipGroupId("new")).applyTo(game);
				join(game);

				assertEquals(List.of(group), groups(game));
				assertEquals(ships, group.groupSize());
				assertEquals(quantity, group.cargo().quantity(), PRECISION);
			}
		}
	}

	@Test
	void should_undo_a_split_after_travelling() {
		Planet far = new Planet(new Coordinates(371.3, 288.9), new Size(1.0), new Resources(1.0));
		for (int leaving = 1; leaving < 30; leaving++) {
			ShipGroup group = freighters(30, new Colonists(10.0 / 3.0 * 30));
			GameContext game = game(new InHyperspace(group, HOME, far, HOME.coordinates()));
			ShipGroupId newId = new ShipGroupId("new");

			new SplitShipGroup(race, group, leaving, newId).applyTo(game);
			ShipGroup separated = game.shipGroups().findById(newId).orElseThrow();
			for (int turn = 0; turn < 10; turn++) {
				game.shipGroups().move(group, game.map());
				game.shipGroups().move(separated, game.map());
			}
			assertEquals(2, game.shipGroups().inHyperspace().size());
			join(game);

			assertEquals(List.of(group), groups(game));
		}
	}

	@Test
	void group_should_not_join_itself_or_other_ships() {
		ShipGroup group = freighter();

		assertThrows(IllegalArgumentException.class, () -> group.join(group));
		assertThrows(IllegalArgumentException.class, () -> group.join(freighters(1, new Capital(1.0))));

		assertEquals(1, group.groupSize());
	}

	private void assertApart(ShipGroupState... states) {
		GameContext game = game(states);

		join(game);

		assertEquals(states.length, game.shipGroups().size());
	}

	private static Stream<Function<ShipGroup, ShipGroupState>> states() {
		return Stream.of(
				group -> new InOrbit(group, HOME),
				group -> new InUpgrade(group, HOME),
				group -> new Launched(group, HOME, AWAY),
				group -> new InTransfer(group, HOME, AWAY),
				group -> new InHyperspace(group, HOME, AWAY, HALFWAY)
		);
	}

	private void join(GameContext game) {
		boolean announced = game.shipGroups().hasEqual(race);
		int before = game.shipGroups().size();
		new JoinEqualShipGroups(race).applyTo(game);
		assertEquals(announced, game.shipGroups().size() < before);
		assertFalse(game.shipGroups().hasEqual(race));
	}

	private List<ShipGroup> groups(GameContext game) {
		List<ShipGroupState> states = new ArrayList<>();
		states.addAll(game.shipGroups().orbiting());
		states.addAll(game.shipGroups().upgrading());
		states.addAll(game.shipGroups().launched());
		states.addAll(game.shipGroups().transferring());
		states.addAll(game.shipGroups().inHyperspace());
		return states.stream().map(ShipGroupState::group).toList();
	}

	private ShipGroupState orbiting(ShipGroup group) {
		return new InOrbit(group, HOME);
	}

	private ShipGroup freighter() {
		return freighters(1, new EmptyCargo());
	}

	private ShipGroup freighters(int size, Cargo cargo) {
		return new ShipGroup(new ShipGroupId(), race, Fixtures.freighter(), size, new TechLevels(), cargo);
	}

	private ShipGroup group(ShipType type, TechLevels levels, Cargo cargo) {
		return new ShipGroup(new ShipGroupId(), race, type, 1, levels, cargo);
	}

	private GameContext game(ShipGroupState... groups) {
		Map<ShipGroup, ShipGroupState> states = new LinkedHashMap<>();
		for (ShipGroupState state : groups) {
			states.put(state.group(), state);
		}
		return new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(HOME, AWAY)), new ShipGroups(states), new Productions());
	}
}
