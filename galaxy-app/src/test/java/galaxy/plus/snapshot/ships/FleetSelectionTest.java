package galaxy.plus.snapshot.ships;

import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.order.JoinFleet;
import galaxy.order.LoadFleet;
import galaxy.order.ScrapFleet;
import galaxy.order.UnloadFleet;
import galaxy.order.UpgradeFleet;
import galaxy.order.UpgradeShipGroup;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Goods;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the player is told about a whole fleet must be what the orders for it do.
 */
class FleetSelectionTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));
	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new CargoBay(10.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Planet home = game.planets().ownedBy(red).stream().max(Comparator.comparingDouble(planet -> planet.size().value())).orElseThrow();
	private final Planet foreign = game.planets().ownedBy(game.races().playing().getLast()).getFirst();

	@Test
	void should_load_the_ships_that_have_room() {
		home.unloadMaterials(new Materials(100.0));
		member(MICE, 3, home);
		assertFalse(facts(home).canLoad(fleet(home), Goods.MATERIALS), "Mice carry nothing");

		ShipGroup haulers = member(HAULER, 2, home);
		assertTrue(facts(home).canLoad(fleet(home), Goods.MATERIALS));
		assertFalse(facts(home).canUnload(fleet(home)));

		game.give(new LoadFleet(red, "Strike", new Materials(1.0)));

		assertEquals(0.0, haulers.availableCapacity(), 1e-9);
		assertFalse(facts(home).canLoad(fleet(home), Goods.MATERIALS), "They are full");
		assertTrue(facts(home).canUnload(fleet(home)));
	}

	@Test
	void should_unload_nothing_if_colonists_cannot_stay() {
		member(HAULER, 2, foreign).load(new Materials(5.0));
		assertTrue(facts(foreign).canUnload(fleet(foreign)));

		member(HAULER, 1, foreign).load(new Colonists(1.0));

		assertFalse(facts(foreign).canUnload(fleet(foreign)));
		assertThrows(IllegalStateException.class, () -> game.give(new UnloadFleet(red, "Strike")));
	}

	@Test
	void should_foretell_what_scrapping_leaves() {
		red.research(Tech.CARGO, 1.0);
		member(MICE, 3, home);
		member(HAULER, 2, home).load(new Colonists(4.0));
		Scrapping foretold = facts(home).scrapping(fleet(home)).orElseThrow();
		assertEquals("Scrap Strike (5 ships)? The planet gets 21.50 materials and 21.50 capital. The 4.00 colonists on board are lost.", foretold.text());
		double materials = home.materials().quantity();

		game.give(new ScrapFleet(red, "Strike"));

		assertEquals(foretold.materials(), home.materials().quantity() - materials, 1e-9);
	}

	/**
	 * The effort is enough for the few haulers, but not for the many.
	 */
	@ParameterizedTest
	@ValueSource(ints = {2, 500})
	void should_foretell_what_an_upgrade_costs(int haulers) {
		ShipGroup mice = member(MICE, 3, home);
		member(HAULER, haulers, home);
		red.research(Tech.ENGINES, 0.5);
		UpgradeOffer offer = facts(home).upgrades(fleet(home)).orElseThrow().offers().getFirst();
		assertTrue(offer.isPossible());
		double before = home.effort().value();

		game.give(new UpgradeFleet(red, "Strike", offer.target()));

		assertEquals(before - home.effort().value(), offer.effort(), 1e-6);
		assertEquals("1.00 to " + new Amount(mice.techLevels().engines().value()).text(), offer.level());
	}

	@Test
	void should_only_upgrade_what_all_ships_need() {
		member(MICE, 3, home);
		member(HAULER, 2, home);
		red.research(Tech.CARGO, 1.0);

		Upgrades upgrades = facts(home).upgrades(fleet(home)).orElseThrow();

		assertEquals(List.of("Engines", "Cargo", "All"), upgrades.offers().stream().map(UpgradeOffer::name).toList());
		assertTrue(upgrades.offers().stream().noneMatch(UpgradeOffer::isPossible));
		assertTrue(upgrades.note().contains("must improve all its ships"), upgrades.note());
		for (UpgradeOffer offer : upgrades.offers()) {
			assertThrows(RuntimeException.class, () -> game.give(new UpgradeFleet(red, "Strike", offer.target())));
		}
	}

	@Test
	void should_show_levels_that_differ() {
		ShipGroup better = member(MICE, 3, home);
		member(MICE, 2, home);
		red.research(Tech.ENGINES, 0.5);
		game.give(new UpgradeShipGroup(red, better, new HighestLevels()));
		assertEquals("1.00 - 1.50", facts(home).upgrades(fleet(home)).orElseThrow().offers().getFirst().level());

		red.research(Tech.ENGINES, 0.5);
		assertEquals("to 2.00", facts(home).upgrades(fleet(home)).orElseThrow().offers().getFirst().level());
	}

	private ShipGroup member(ShipType type, int ships, Planet planet) {
		ShipGroup group = new ShipGroup(red, type, ships);
		game.shipGroups().orbit(group, planet);
		game.give(new JoinFleet(red, group, "Strike"));
		return group;
	}

	private ShipSelection fleet(Planet planet) {
		ShipGroupFacts facts = facts(planet);
		return facts.wholeFleet(facts.own().getFirst()).orElseThrow();
	}

	private ShipGroupFacts facts(Planet planet) {
		return new ShipGroupFacts(new GalaxySnapshot(game, generated.player()), planet.planetId());
	}
}
