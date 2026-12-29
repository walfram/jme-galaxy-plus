package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.context.Planets;
import galaxy.context.Productions;
import galaxy.context.Races;
import galaxy.context.ShipGroups;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.state.InOrbit;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GiftPartOfGroupTest {
	private static final ShipGroupId NEW = new ShipGroupId("new");

	private final Race red = new Race("Red");
	private final Race green = new Race("Green");
	private final Race gone = new Race("Gone");
	private final Planet home = Fixtures.developedPlanet(red);
	private final ShipGroup group = new ShipGroup(red, Fixtures.freighter(), 5);
	private final ShipGroups shipGroups = new ShipGroups(Map.of(group, new InOrbit(group, home)));
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(red, green)), new Planets(List.of(home)), shipGroups, new Productions());

	@Test
	void should_give_some_with_their_share_of_the_cargo() {
		group.load(new Materials(10.0));
		game.give(new JoinFleet(red, group, "Strike"));

		give(red, 2, green);

		ShipGroup gift = shipGroups.findById(NEW).orElseThrow();
		assertEquals(green, gift.owner());
		assertEquals(2, gift.groupSize());
		assertEquals(4.0, gift.cargo().quantity(), 1e-9);
		assertEquals(Optional.empty(), shipGroups.fleetOf(gift));
		assertEquals(red, group.owner());
		assertEquals(3, group.groupSize());
		assertEquals(List.of(group), shipGroups.fleet(red, "Strike"));
	}

	@Test
	void should_give_all_without_splitting() {
		give(red, 5, green);

		assertEquals(1, shipGroups.size());
		assertEquals(green, shipGroups.findById(group.shipGroupId()).orElseThrow().owner());
	}

	@Test
	void should_refuse_without_splitting() {
		assertThrows(IllegalArgumentException.class, () -> give(red, 0, green));
		assertThrows(IllegalArgumentException.class, () -> give(red, 6, green));
		assertThrows(IllegalArgumentException.class, () -> give(red, 2, red));
		assertThrows(IllegalArgumentException.class, () -> give(green, 2, red));
		assertThrows(IllegalStateException.class, () -> give(red, 2, gone));

		assertEquals(1, shipGroups.size());
		assertEquals(5, group.groupSize());
	}

	private void give(Race giver, int ships, Race recipient) {
		game.give(new GiftPartOfGroup(giver, group, ships, NEW, recipient));
	}
}
