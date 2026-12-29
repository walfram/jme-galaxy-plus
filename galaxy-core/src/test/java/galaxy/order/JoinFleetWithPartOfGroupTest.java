package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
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
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JoinFleetWithPartOfGroupTest {
	private static final ShipGroupId NEW = new ShipGroupId("new");

	private final Race race = new Race("Red");
	private final Planet home = Fixtures.developedPlanet(race);
	private final Planet near = new Planet(new Coordinates(30, 2), new Size(100), new Resources(1));
	private final ShipGroup group = new ShipGroup(race, Fixtures.hauler(), 5);
	private final ShipGroup distant = new ShipGroup(race, Fixtures.hauler(), 1);
	private final ShipGroups shipGroups = new ShipGroups(Map.of(group, new InOrbit(group, home), distant, new InOrbit(distant, near)));
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home, near)), shipGroups, new Productions());

	@Test
	void should_put_some_into_a_fleet_and_leave_the_others() {
		join(2, "Strike");

		ShipGroup joined = shipGroups.findById(NEW).orElseThrow();
		assertEquals(2, joined.groupSize());
		assertEquals(List.of(joined), shipGroups.fleet(race, "Strike"));
		assertEquals(3, group.groupSize());
		assertEquals(Optional.empty(), shipGroups.fleetOf(group));
	}

	@Test
	void should_keep_the_group_when_all_join() {
		join(5, "Strike");

		assertEquals(List.of(group), shipGroups.fleet(race, "Strike"));
		assertEquals(2, shipGroups.size());
	}

	@Test
	void should_leave_the_others_in_the_fleet_they_were_in() {
		join(5, "Strike");
		join(2, "Guard");

		assertEquals(List.of(group), shipGroups.fleet(race, "Strike"));
		assertEquals(List.of(shipGroups.findById(NEW).orElseThrow()), shipGroups.fleet(race, "Guard"));
	}

	@Test
	void should_refuse_without_splitting() {
		game.give(new JoinFleet(race, distant, "Far"));

		String reason = assertThrows(IllegalStateException.class, () -> join(2, "Far")).getMessage();
		assertEquals("Ship group 5 x %s isn't where fleet Far is".formatted(group.type().name()), reason);
		assertThrows(IllegalArgumentException.class, () -> join(2, " "));
		assertThrows(IllegalArgumentException.class, () -> join(0, "Strike"));
		assertThrows(IllegalArgumentException.class, () -> join(6, "Strike"));

		assertEquals(5, group.groupSize());
		assertEquals(2, shipGroups.size());
	}

	private void join(int ships, String name) {
		game.give(new JoinFleetWithPartOfGroup(race, group, ships, NEW, name));
	}
}
