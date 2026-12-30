package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipGroupRowTest {
	// slow, because almost all of it is cargo bay
	private static final ShipType SNAIL = new ShipType("Snail", new Engines(1.0), new CargoBay(99.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final Planet foreign = game.planets().ownedBy(green).getFirst();

	@Test
	void should_list_only_ships_of_the_player() {
		orbiting(green);
		orbiting(red).load(new Materials(5.0));

		assertEquals(1, rows().size());
		ShipGroupRow row = rows().getFirst();
		assertEquals(List.of("Snail", "2", "5.00 materials", home.name(), "", ""), cells(row));
	}

	@Test
	void should_follow_ships_from_planet_to_planet() {
		ShipGroup snails = orbiting(red);
		game.shipGroups().launch(snails, foreign);
		ShipGroupRow leaving = rows().getFirst();
		assertEquals(home.name(), leaving.place());
		assertEquals("#" + foreign.name(), leaving.destination());
		assertTrue(leaving.arrival().matches("\\d+ turns"), leaving.arrival());

		game.shipGroups().enterHyperspace(snails);
		game.shipGroups().move(snails, game.map());

		ShipGroupRow travelling = rows().getFirst();
		assertEquals(leaving.id(), travelling.id());
		assertEquals("On the way", travelling.place());
		assertEquals("#" + foreign.name(), travelling.destination());
	}

	private List<String> cells(ShipGroupRow row) {
		return List.of(row.design(), row.ships(), row.cargo(), row.place(), row.destination(), row.arrival());
	}

	private List<ShipGroupRow> rows() {
		return new GalaxySnapshot(game, generated.player()).shipGroupRows();
	}

	private ShipGroup orbiting(Race owner) {
		ShipGroup group = new ShipGroup(owner, SNAIL, 2);
		game.shipGroups().orbit(group, home);
		return group;
	}
}
