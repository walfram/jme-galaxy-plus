package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Also tests {@link UnloadPartOfGroup}.
 */
class LoadPartOfGroupTest {
	private static final ShipGroupId NEW = new ShipGroupId("new");

	private final Race race = new Race("Red");
	private final Planet home = Fixtures.developedPlanet(race);
	private final ShipGroup group = new ShipGroup(race, Fixtures.hauler(), 5);
	private final double perShip = group.cargoCapacity() / 5;
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home)),
			new ShipGroups(Map.of(group, new InOrbit(group, home))), new Productions());

	@BeforeEach
	void setup() {
		home.unloadMaterials(new Materials(1000.0));
	}

	@Test
	void should_load_some_and_leave_the_others_empty() {
		load(2, new Materials(2 * perShip));

		assertEquals(3, group.groupSize());
		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(2, part().groupSize());
		assertEquals(2 * perShip, part().cargo().quantity(), 1e-9);
		assertEquals(1000.0 - 2 * perShip, home.materials().quantity(), 1e-9);
	}

	@Test
	void should_keep_the_group_when_all_are_loaded_and_unloaded() {
		load(5, new Materials(5 * perShip));
		assertEquals(5 * perShip, group.cargo().quantity(), 1e-9);

		unload(5);
		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(1000.0, home.materials().quantity(), 1e-9);
		assertEquals(1, game.shipGroups().size());
	}

	@Test
	void should_unload_some_and_let_the_others_keep_theirs() {
		load(5, new Materials(5 * perShip));

		unload(2);

		assertEquals(3 * perShip, group.cargo().quantity(), 1e-9);
		assertEquals(new EmptyCargo(), part().cargo());
		assertEquals(1000.0 - 3 * perShip, home.materials().quantity(), 1e-9);
	}

	@Test
	void should_refuse_without_splitting() {
		assertThrows(IllegalStateException.class, () -> unload(2), "They are empty");
		assertThrows(IllegalStateException.class, () -> load(2, new Capital(1.0)), "There is none");
		assertThrows(IllegalArgumentException.class, () -> load(2, new Materials(3 * perShip)), "Too much for two");
		assertThrows(IllegalArgumentException.class, () -> load(0, new Materials(1.0)));
		assertThrows(IllegalArgumentException.class, () -> load(6, new Materials(1.0)));

		assertEquals(5, group.groupSize());
		assertEquals(new EmptyCargo(), group.cargo());
		assertEquals(1, game.shipGroups().size());
		assertEquals(1000.0, home.materials().quantity());
	}

	private void load(int ships, Cargo cargo) {
		new LoadPartOfGroup(race, group, ships, NEW, cargo).applyTo(game);
	}

	private void unload(int ships) {
		new UnloadPartOfGroup(race, group, ships, NEW).applyTo(game);
	}

	private ShipGroup part() {
		return game.shipGroups().findById(NEW).orElseThrow();
	}
}
