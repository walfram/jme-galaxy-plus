package galaxy.plus.snapshot.ships;

import galaxy.Planet;
import galaxy.Race;
import galaxy.Tech;
import galaxy.context.GameContext;
import galaxy.order.UpgradePartOfGroup;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.Amount;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipyardTest {
	private static final ShipType GUNSHIP = new ShipType("Gunship", new Engines(4.0), new Weapons(1, 3.0), new Shields(4.0), new CargoBay(0.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).stream().max(Comparator.comparingDouble(planet -> planet.size().value())).orElseThrow();

	/**
	 * The small number of ships gets the whole upgrade, and the large one only a part.
	 */
	@ParameterizedTest
	@CsvSource({"3, 0", "3, 1", "3, 2", "3, 3", "500, 0", "500, 1", "500, 2", "500, 3"})
	void should_offer_what_the_order_does(int ships, int number) {
		research(0.337);
		ShipGroup group = orbiting(red, home, ships + 1);
		UpgradeOffer offer = upgrades(group, home, ships).offers().get(number);
		assertTrue(offer.isPossible());

		double before = home.effort().value();
		ShipGroupId part = new ShipGroupId();
		game.give(new UpgradePartOfGroup(red, group, ships, part, offer.target()));

		assertEquals(before - home.effort().value(), offer.effort(), 1e-6);
		if (number < 3) {
			Tech tech = List.of(Tech.ENGINES, Tech.WEAPONS, Tech.SHIELDS).get(number);
			assertEquals("1.00 to " + new Amount(game.shipGroups().findById(part).orElseThrow().techLevels().level(tech).value()).text(), offer.level());
		} else {
			assertEquals(ships == 3 ? "" : "in part", offer.level());
		}
	}

	@Test
	void should_only_show_levels_when_nothing_is_better() {
		Upgrades upgrades = upgrades(orbiting(red, home, 3), home, 3);

		assertEquals(List.of("Engines", "Weapons", "Shields", "All"), upgrades.offers().stream().map(UpgradeOffer::name).toList());
		assertEquals("1.00", upgrades.offers().getFirst().level());
		assertEquals("", upgrades.offers().getFirst().cost());
		assertTrue(upgrades.offers().stream().noneMatch(UpgradeOffer::isPossible));
		assertEquals("", upgrades.note());
	}

	@Test
	void should_say_why_ships_cannot_be_upgraded_now() {
		research(1.0);
		Planet foreign = game.planets().ownedBy(green).getFirst();
		assertRefused("own planets", upgrades(orbiting(red, foreign, 3), foreign, 3));

		ShipGroup leaving = orbiting(red, home, 3);
		game.shipGroups().launch(leaving, foreign);
		assertRefused("to leave", upgrades(leaving, home, 3));

		home.spend(1e9);
		assertRefused("no effort left", upgrades(orbiting(red, home, 3), home, 3));
	}

	@Test
	void should_not_offer_anything_for_ships_of_others() {
		ShipGroup foreign = orbiting(green, home, 3);
		ShipGroupFacts facts = facts(home);
		assertTrue(facts.upgrades(new ShipSelection(facts.groups().getFirst(), 3)).isEmpty());
		assertEquals(foreign.shipGroupId(), facts.groups().getFirst().id());
	}

	@Test
	void should_upgrade_again_in_the_same_turn() {
		research(1.0);
		ShipGroup group = orbiting(red, home, 3);
		game.give(new UpgradePartOfGroup(red, group, 3, new ShipGroupId(), upgrades(group, home, 3).offers().getFirst().target()));

		List<UpgradeOffer> offers = upgrades(group, home, 3).offers();

		assertEquals("2.00", offers.getFirst().level());
		assertFalse(offers.getFirst().isPossible());
		assertTrue(offers.get(1).isPossible());
		assertEquals("Red: 3 x Gunship, in upgrade", facts(home).groups().getFirst().text());
	}

	private void assertRefused(String reason, Upgrades upgrades) {
		assertTrue(upgrades.offers().stream().noneMatch(UpgradeOffer::isPossible));
		assertTrue(upgrades.note().contains(reason), upgrades.note());
	}

	private void research(double levels) {
		for (Tech tech : Tech.values()) {
			red.research(tech, levels);
		}
	}

	private Upgrades upgrades(ShipGroup group, Planet planet, int ships) {
		ShipGroupFacts facts = facts(planet);
		ShipGroupSnapshot seen = facts.groups().stream().filter(other -> other.id().equals(group.shipGroupId())).findFirst().orElseThrow();
		return facts.upgrades(new ShipSelection(seen, ships)).orElseThrow();
	}

	private ShipGroupFacts facts(Planet planet) {
		return new ShipGroupFacts(new GalaxySnapshot(game, generated.player()), planet.planetId());
	}

	private ShipGroup orbiting(Race owner, Planet planet, int ships) {
		ShipGroup group = new ShipGroup(owner, GUNSHIP, ships);
		game.shipGroups().orbit(group, planet);
		return group;
	}
}
