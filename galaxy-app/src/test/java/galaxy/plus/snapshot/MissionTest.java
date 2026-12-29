package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionTest {
	private final GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
	private final Race red = game.races().playing().getFirst();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final Planet other = game.planets().ownedBy(red).getLast();
	private final Planet enemy = game.planets().ownedBy(game.races().playing().getLast()).getFirst();
	private final Mission mission = new Mission(game, new ShipGroup(red, new ShipType("Mice", new Engines(1.0)), 5), 3, home);

	@Test
	void should_say_how_long_the_way_is_or_why_there_is_none() {
		assertEquals("Send 3 x Mice", mission.title());
		assertTrue(mission.target(other.planetId()).text().matches("Planet %s: \\d+ turns?".formatted(other.name())));
		assertEquals("They stay at planet " + home.name(), mission.target(home.planetId()).text());
		assertTrue(mission.target(enemy.planetId()).text().startsWith("Planet #%s is too far away".formatted(enemy.name())));
	}

	@Test
	void should_know_where_ships_can_go() {
		assertTrue(mission.reachable().contains(other.planetId()));
		assertFalse(mission.reachable().contains(home.planetId()));
		assertFalse(mission.reachable().contains(enemy.planetId()));
	}
}
