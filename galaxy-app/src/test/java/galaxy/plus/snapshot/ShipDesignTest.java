package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Product;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.StartProduction;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.production.PlanetFactory;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipDesignTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));

	private final GameContext game = new GeneratedGame(new GameOptions(2, 5), 1).start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();

	@Test
	void should_count_the_ships_of_its_owner() {
		assertEquals("Mice", design().text());
		assertTrue(design().canBeRemoved());

		game.shipGroups().orbit(new ShipGroup(green, MICE, 7), home);
		assertTrue(design().canBeRemoved(), "Those are someone else's");

		game.shipGroups().orbit(new ShipGroup(red, MICE), home);
		assertEquals("Mice: 1 ship", design().text());
		assertFalse(design().canBeRemoved());
		assertTrue(design().canBeRenamed(), "The ships get the new name too");

		game.shipGroups().orbit(new ShipGroup(red, MICE, 2), home);
		assertEquals("Mice: 3 ships", design().text());
	}

	@Test
	void should_keep_a_design_that_is_being_built() {
		red.shipTypes().add(MICE);
		game.give(new StartProduction(red, home, new PlanetFactory(home, game.shipGroups()).productionOf(new Product.ShipsOf(MICE))));

		assertEquals(new ShipDesign(MICE, 0, 1), design());
		assertFalse(design().canBeRemoved());
		assertFalse(design().canBeRenamed());
	}

	private ShipDesign design() {
		return new ShipDesign(MICE, red, game);
	}
}
