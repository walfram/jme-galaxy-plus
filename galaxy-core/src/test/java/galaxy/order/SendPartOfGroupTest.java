package galaxy.order;

import galaxy.Fixtures;
import galaxy.GalaxyMap;
import galaxy.Order;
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
import galaxy.state.Launched;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SendPartOfGroupTest {
	private static final ShipGroupId NEW = new ShipGroupId("new");

	private final Race race = new Race("Red");
	private final Planet home = Fixtures.developedPlanet(race);
	private final Planet near = new Planet(new Coordinates(30, 2), new Size(100), new Resources(1));
	private final Planet far = new Planet(new Coordinates(101, 2), new Size(100), new Resources(1));
	private final ShipGroup group = new ShipGroup(race, Fixtures.hauler(), 5);
	private final GameContext game = new GameContext(new GalaxyMap(1000.0), new Races(List.of(race)), new Planets(List.of(home, near, far)),
			new ShipGroups(Map.of(group, new InOrbit(group, home))), new Productions());

	@Test
	void should_send_some_and_leave_the_others() {
		send(2, near).applyTo(game);

		assertEquals(3, group.groupSize());
		assertEquals(home, game.shipGroups().findPlanet(group).orElseThrow());
		ShipGroup sent = game.shipGroups().findById(NEW).orElseThrow();
		assertEquals(2, sent.groupSize());
		assertEquals(List.of(new Launched(sent, home, near)), game.shipGroups().launched());
	}

	@Test
	void should_keep_the_group_when_all_go() {
		send(5, near).applyTo(game);

		assertEquals(List.of(new Launched(group, home, near)), game.shipGroups().launched());
		assertEquals(1, game.shipGroups().size());
	}

	@Test
	void should_refuse_without_splitting() {
		String reason = assertThrows(IllegalStateException.class, () -> send(2, far).applyTo(game)).getMessage();
		assertEquals("Planet #%s is too far away: 100.00 from %s, the nearest planet of Red, whose engines reach 40.00".formatted(far.name(), home.name()), reason);
		assertThrows(IllegalArgumentException.class, () -> send(0, near).applyTo(game));
		assertThrows(IllegalArgumentException.class, () -> send(6, near).applyTo(game));

		assertEquals(5, group.groupSize());
		assertEquals(1, game.shipGroups().size());
		assertEquals(1, game.shipGroups().orbiting().size());
	}

	private Order send(int ships, Planet destination) {
		return new SendPartOfGroup(race, group, ships, NEW, home, destination);
	}
}
