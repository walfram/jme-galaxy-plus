package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Materials;
import galaxy.context.*;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.*;
import galaxy.state.InOrbit;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NameShipTypeTest {

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final ShipType freighter = Fixtures.freighter();
	private final ShipType truck = freighter.renamed("Truck");
	private final Planet home = Fixtures.developedPlanet(red);
	private final Planet other = Fixtures.emptyPlanet();
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)),
			new Planets(List.of(home, other)), shipGroups, new Productions());

	@BeforeEach
	void setUp() {
		red.shipTypes().add(freighter);
	}

	@Test
	void should_rename_the_type_and_free_the_old_name() {
		name(freighter, "Truck");

		assertTrue(red.shipTypes().contains(truck));
		assertEquals(1, red.shipTypes().size());
		game.give(new DefineShipType(red, new ShipType("Freighter", new Engines(1.0))));
	}

	@Test
	void should_rename_ships_wherever_they_are() {
		ShipGroup orbiting = group(red);
		ShipGroup launched = group(red);
		ShipGroup flying = group(red);
		ShipGroup old = new ShipGroup(red, freighter, new TechLevels(0.5, 0.0, 0.5, 0.5));
		shipGroups.orbit(old, home);
		game.give(new UpgradeShipGroup(red, old, new HighestLevels()));
		game.give(new SendShipGroup(red, launched, home, other));
		game.give(new SendShipGroup(red, flying, home, other));
		shipGroups.enterHyperspace(flying);

		name(freighter, "Truck");

		for (ShipGroup group : List.of(orbiting, launched, flying, old)) {
			assertEquals(truck, group.type());
		}
		assertEquals(1, shipGroups.upgrading().size());
		assertEquals(1, shipGroups.launched().size());
		assertEquals(1, shipGroups.inHyperspace().size());
	}

	@Test
	void should_keep_everything_else_of_the_ships() {
		ShipGroup group = group(red);
		group.load(new Materials(10.0));
		game.give(new JoinFleet(red, group, "Supply"));
		ShipGroupId id = group.shipGroupId();

		name(freighter, "Truck");

		assertEquals(id, group.shipGroupId());
		assertEquals(new Materials(10.0), group.cargo());
		assertEquals(List.of(group), shipGroups.fleet(red, "Supply"));
		assertEquals(List.of(new InOrbit(group, home)), shipGroups.orbiting());
	}

	@Test
	void should_leave_other_types_and_races_alone() {
		green.shipTypes().add(freighter);
		ShipGroup foreign = group(green);
		ShipGroup drones = new ShipGroup(red, Fixtures.drone());
		shipGroups.orbit(drones, home);

		name(freighter, "Truck");

		assertEquals(freighter, foreign.type());
		assertTrue(green.shipTypes().contains(freighter));
		assertEquals(Fixtures.drone(), drones.type());
	}

	@Test
	void same_design_should_become_one_type() {
		red.shipTypes().add(truck);
		ShipGroup first = group(red);
		ShipGroup second = new ShipGroup(red, truck);
		shipGroups.orbit(second, home);

		name(freighter, "Truck");

		assertEquals(1, red.shipTypes().size());
		assertEquals(2, shipGroups.size());
		game.give(new JoinEqualShipGroups(red));
		assertEquals(List.of(first), shipGroups.atPlanet(home));
		assertEquals(2, first.groupSize());
	}

	@Test
	void should_drop_spaces_around_the_name() {
		ShipGroup group = group(red);

		name(freighter, " Truck  ");

		assertEquals(truck, group.type());
		assertTrue(red.shipTypes().contains(truck));
	}

	@Test
	void should_accept_the_name_it_already_has() {
		name(freighter, "Freighter");

		assertTrue(red.shipTypes().contains(freighter));
		assertEquals(1, red.shipTypes().size());
	}

	@ParameterizedTest
	@ValueSource(strings = {"", "  ", "drone"})
	void should_refuse_a_blank_name_or_one_of_a_different_design(String name) {
		red.shipTypes().add(Fixtures.drone());
		ShipGroup group = group(red);

		refused(new NameShipType(red, freighter, name));

		assertEquals(freighter, group.type());
		assertTrue(red.shipTypes().contains(freighter));
		assertTrue(red.shipTypes().contains(Fixtures.drone()));
	}

	@Test
	void should_refuse_a_type_the_race_does_not_have() {
		refused(new NameShipType(green, freighter, "Truck"));
		refused(new NameShipType(red, Fixtures.drone(), "Probe"));

		assertEquals(0, green.shipTypes().size());
	}

	@Test
	void should_refuse_a_type_being_built() {
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, freighter, shipGroups)));
		refused(new NameShipType(red, freighter, "Truck"));
		assertTrue(red.shipTypes().contains(freighter));

		red.shipTypes().add(Fixtures.drone());
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, Fixtures.drone(), shipGroups)));
		name(freighter, "Truck");
		game.give(new StartProduction(red, home, new ShipGroupBuildProduction(home, truck, shipGroups)));
	}

	private void name(ShipType type, String name) {
		game.give(new NameShipType(red, type, name));
	}

	private void refused(Order order) {
		assertThrows(RuntimeException.class, () -> game.give(order));
	}

	private ShipGroup group(Race owner) {
		ShipGroup group = new ShipGroup(owner, freighter);
		shipGroups.orbit(group, home);
		return group;
	}
}
