package galaxy.plus.snapshot.ships;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Capital;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Goods;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.Shields;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipGroupFactsTest {
	private static final ShipType HAULER = new ShipType("Hauler", new Engines(10.0), new Weapons(), new Shields(), new CargoBay(10.0));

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

	@Test
	void should_load_what_is_in_stock_and_fits() {
		ShipGroup haulers = orbiting(red, HAULER);
		assertFalse(canLoad(Goods.MATERIALS), "There are none");

		home.unloadMaterials(new Materials(100.0));
		home.unloadCapital(new Capital(100.0));
		assertTrue(canLoad(Goods.MATERIALS));
		assertTrue(canLoad(Goods.CAPITAL));
		assertFalse(facts().canUnload(new ShipSelection(facts().groups().getFirst(), 1)));

		haulers.load(new Materials(5.0));
		assertEquals("Red: 2 x Hauler (5.00 materials)", facts().groups().getFirst().text());
		assertTrue(canLoad(Goods.MATERIALS));
		assertFalse(canLoad(Goods.CAPITAL), "They carry something else");
		assertTrue(facts().canUnload(new ShipSelection(facts().groups().getFirst(), 1)));

		haulers.load(new Materials(haulers.availableCapacity()));
		assertFalse(canLoad(Goods.MATERIALS), "They are full");
	}

	@Test
	void should_offer_no_cargo_to_ships_without_a_bay_or_of_others() {
		home.unloadMaterials(new Materials(100.0));
		orbiting(red, new ShipType("Mice", new Engines(1.0)));
		orbiting(green, HAULER).load(new Materials(1.0));

		assertEquals(List.of(), facts().carriers());
		assertFalse(facts().canUnload(new ShipSelection(facts().groups().getLast(), 1)));
	}

	@Test
	void should_leave_colonists_only_where_they_can_live() {
		Planet free = game.planets().all().stream().filter(planet -> planet.owner().isEmpty()).findFirst().orElseThrow();
		Planet foreign = game.planets().ownedBy(green).getFirst();
		for (Planet planet : List.of(free, foreign)) {
			ShipGroup settlers = new ShipGroup(red, HAULER);
			settlers.load(new Colonists(1.0));
			game.shipGroups().orbit(settlers, planet);
		}

		assertTrue(factsAt(free).canUnload(new ShipSelection(factsAt(free).groups().getFirst(), 1)));
		assertFalse(factsAt(foreign).canUnload(new ShipSelection(factsAt(foreign).groups().getFirst(), 1)));
	}

	private boolean canLoad(Goods goods) {
		return facts().canLoad(new ShipSelection(facts().groups().getFirst(), 1), goods);
	}

	private ShipGroupFacts factsAt(Planet planet) {
		return new ShipGroupFacts(new GalaxySnapshot(game, generated.player()), planet.planetId());
	}

	private ShipGroupFacts facts() {
		return factsAt(home);
	}

	private ShipGroup orbiting(Race owner, ShipType type) {
		ShipGroup group = new ShipGroup(owner, type, 2);
		game.shipGroups().orbit(group, home);
		return group;
	}
}
