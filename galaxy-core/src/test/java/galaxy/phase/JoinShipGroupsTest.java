package galaxy.phase;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.order.SplitShipGroup;
import galaxy.order.StartProduction;
import galaxy.production.ShipGroupBuildProduction;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class JoinShipGroupsTest {

	private final Race active = new Race("Red");
	private final Race asleep = new Race("Blue");
	private final Planet planet = Fixtures.developedPlanet(active);
	private final Planet otherPlanet = Fixtures.developedPlanet(asleep);
	private final ShipGroups shipGroups = new ShipGroups();
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(active, asleep)),
			new Planets(List.of(planet, otherPlanet)), shipGroups, new Productions());

	@Test
	void should_join_only_for_races_without_orders() {
		ShipGroup drones = drones(active, planet, 10);
		drones(asleep, otherPlanet, 1);
		drones(asleep, otherPlanet, 2);

		game.give(new SplitShipGroup(active, drones, 3, new ShipGroupId("new")));
		playTurn();

		assertEquals(List.of(7, 3), sizes(planet));
		assertEquals(List.of(3), sizes(otherPlanet));
	}

	@Test
	void should_join_in_the_next_turn_without_orders() {
		ShipGroup drones = drones(active, planet, 10);
		game.give(new SplitShipGroup(active, drones, 3, new ShipGroupId("new")));

		playTurn();
		assertFalse(active.hasGivenOrders());
		playTurn();

		assertEquals(List.of(10), sizes(planet));
	}

	@Test
	void refused_order_should_count_as_given() {
		ShipGroup drones = drones(active, planet, 10);
		drones(active, planet, 1);

		assertThrows(IllegalArgumentException.class, () -> game.give(new SplitShipGroup(active, drones, 10, new ShipGroupId())));
		playTurn();

		assertEquals(List.of(10, 1), sizes(planet));
	}

	@Test
	void ships_built_every_turn_should_end_up_in_one_group() {
		active.shipTypes().add(Fixtures.drone());
		game.give(new StartProduction(active, planet, new ShipGroupBuildProduction(planet, Fixtures.drone(), shipGroups)));

		for (int turn = 0; turn < 3; turn++) {
			playTurn();
		}

		// 99 mass is made each turn, and a drone needs 1
		assertEquals(List.of(297), sizes(planet));
	}

	private void playTurn() {
		new StandardTurn(new Random(1)).execute(game);
	}

	private ShipGroup drones(Race race, Planet place, int size) {
		ShipGroup group = new ShipGroup(race, Fixtures.drone(), size);
		shipGroups.orbit(group, place);
		return group;
	}

	private List<Integer> sizes(Planet place) {
		return shipGroups.atPlanet(place).stream().map(ShipGroup::groupSize).toList();
	}
}
