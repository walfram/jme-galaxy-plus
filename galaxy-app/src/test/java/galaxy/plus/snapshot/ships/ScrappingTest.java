package galaxy.plus.snapshot.ships;

import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.order.ScrapPartOfGroup;
import galaxy.order.UpgradeShipGroup;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScrappingTest {
	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new CargoBay(10.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final ShipGroup haulers = new ShipGroup(red, HAULER, 5);

	@ParameterizedTest
	@CsvSource({"0, none, 2", "0.204, none, 5", "1, materials, 2", "0.5, capital, 5", "0.5, colonists, 3"})
	void should_foretell_what_the_order_does(double research, String cargo, int ships) {
		red.research(Tech.CARGO, research);
		haulers.load(cargo(cargo));
		game.shipGroups().orbit(haulers, home);
		Scrapping foretold = facts().scrapping(new ShipSelection(facts().groups().getFirst(), ships)).orElseThrow();
		double materials = home.materials().quantity();
		double capital = home.capital().quantity() + home.industry().value();

		game.give(new ScrapPartOfGroup(red, haulers, ships));

		assertEquals(home.materials().quantity() - materials, foretold.materials(), 1e-9);
		assertEquals(home.capital().quantity() + home.industry().value() - capital, foretold.capital(), 1e-9);
		assertEquals(cargo.equals("colonists") ? 5.0 * ships / 5 : 0.0, foretold.colonists(), 1e-9);
	}

	@Test
	void should_ask() {
		game.shipGroups().orbit(haulers, home);
		assertEquals("Scrap 2 x Hauler? The planet gets 40.00 materials.", text(2));

		red.research(Tech.CARGO, 1.0);
		haulers.load(new Colonists(5.0));
		assertEquals("Scrap 2 x Hauler? The planet gets 20.00 materials and 20.00 capital. The 2.00 colonists on board are lost.", text(2));
	}

	@Test
	void should_scrap_ships_in_upgrade_too() {
		red.research(Tech.ENGINES, 1.0);
		game.shipGroups().orbit(haulers, home);
		game.give(new UpgradeShipGroup(red, haulers, new HighestLevels()));

		assertTrue(facts().scrapping(new ShipSelection(facts().groups().getFirst(), 5)).isPresent());
	}

	@Test
	void should_scrap_only_own_ships() {
		game.shipGroups().orbit(new ShipGroup(green, HAULER, 5), home);

		assertTrue(facts().scrapping(new ShipSelection(facts().groups().getFirst(), 1)).isEmpty());
	}

	private String text(int ships) {
		return facts().scrapping(new ShipSelection(facts().groups().getFirst(), ships)).orElseThrow().text();
	}

	private Cargo cargo(String kind) {
		return switch (kind) {
			case "materials" -> new Materials(5.0);
			case "capital" -> new Capital(5.0);
			case "colonists" -> new Colonists(5.0);
			default -> new EmptyCargo();
		};
	}

	private ShipGroupFacts facts() {
		return new ShipGroupFacts(new GalaxySnapshot(game, generated.player()), home.planetId());
	}
}
