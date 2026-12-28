package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.menu.GameOptions;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipGroupFactsTest {
	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final Planet other = game.planets().ownedBy(red).getLast();

	@Test
	void should_let_the_player_send_only_own_ships_that_can_fly() {
		orbiting(green, new ShipType("Drone", new Engines(1.0)));
		orbiting(red, new ShipType("Box", new CargoBay(1.0)));
		orbiting(red, new ShipType("Mice", new Engines(1.0)));

		ShipGroupFacts facts = facts();

		assertEquals(List.of("Green: 2 x Drone", "Red: 2 x Box", "Red: 2 x Mice"), facts.groups().stream().map(ShipGroupSnapshot::text).toList());
		assertEquals(List.of("Red: 2 x Mice"), facts.sendable().stream().map(ShipGroupSnapshot::text).toList());
	}

	@Test
	void should_tell_where_ships_go() {
		ShipGroup mice = orbiting(red, new ShipType("Mice", new Engines(1.0)));
		game.shipGroups().launch(mice, other);

		String text = facts().groups().getFirst().text();

		assertTrue(text.matches("Red: 2 x Mice to %s, \\d+ turns?".formatted(other.name())), text);
		assertEquals(1, facts().sendable().size(), "They can still go somewhere else");
	}

	private ShipGroupFacts facts() {
		return new ShipGroupFacts(new GalaxySnapshot(game, generated.player()), home.planetId());
	}

	private ShipGroup orbiting(Race owner, ShipType type) {
		ShipGroup group = new ShipGroup(owner, type, 2);
		game.shipGroups().orbit(group, home);
		return group;
	}
}
