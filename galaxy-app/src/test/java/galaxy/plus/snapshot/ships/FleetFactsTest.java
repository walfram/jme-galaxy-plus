package galaxy.plus.snapshot.ships;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.JoinFleet;
import galaxy.order.SendFleet;
import galaxy.plus.game.GameOptions;
import galaxy.plus.game.GeneratedGame;
import galaxy.plus.snapshot.GalaxySnapshot;
import galaxy.plus.snapshot.Mission;
import galaxy.plus.snapshot.ShipGroupSnapshot;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetFactsTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));
	private static final ShipType SNAIL = new ShipType("Snail", new Engines(1.0), new CargoBay(9.0));

	private final GeneratedGame generated = new GeneratedGame(new GameOptions(2, 5), 1);
	private final GameContext game = generated.start();
	private final Race red = game.races().playing().getFirst();
	private final Race green = game.races().playing().getLast();
	private final Planet home = game.planets().ownedBy(red).getFirst();
	private final Planet other = game.planets().ownedBy(red).getLast();
	private final ShipGroup mice = orbiting(red, MICE, 3, home);

	@Test
	void should_offer_a_new_fleet_and_those_at_the_same_place() {
		assertEquals("In no fleet", fleetOf(mice).text());
		assertEquals("Fleet 1", fleetOf(mice).freeName());

		join(orbiting(red, SNAIL, 2, home), "Fleet 1");
		join(orbiting(red, SNAIL, 2, other), "Fleet 2");

		assertEquals(List.of("Fleet 1"), fleetOf(mice).others());
		assertEquals("Fleet 3", fleetOf(mice).freeName());
	}

	@Test
	void should_count_all_ships_of_the_fleet() {
		join(mice, "Strike");
		join(orbiting(red, SNAIL, 2, home), "Strike");

		assertEquals("Strike: 5 ships", fleetOf(mice).text());
		assertTrue(facts().canSend(whole(mice)));
		assertEquals(List.of(), fleetOf(mice).others());

		join(orbiting(red, new ShipType("Box", new CargoBay(1.0)), 1, home), "Strike");
		assertFalse(facts().canSend(whole(mice)), "The box has no engines");
	}

	@Test
	void should_not_offer_a_fleet_that_leaves() {
		ShipGroup snails = orbiting(red, SNAIL, 2, home);
		join(snails, "Strike");
		game.give(new SendFleet(red, "Strike", other));
		assertEquals(List.of(), fleetOf(mice).others());

		game.shipGroups().launch(mice, other);
		assertEquals(List.of("Strike"), fleetOf(mice).others(), "Both go the same way, though not equally fast");
		join(mice, "Strike");
	}

	@Test
	void should_show_only_fleets_of_the_player() {
		ShipGroup foreign = orbiting(green, MICE, 1, home);
		game.give(new JoinFleet(green, foreign, "Secret"));
		join(mice, "Strike");

		assertEquals(List.of("Red: 3 x Mice in Strike", "Green: 1 x Mice"), facts().groups().stream().map(ShipGroupSnapshot::text).toList());
		assertEquals(Optional.empty(), facts().fleet(snapshot(foreign)));
		assertEquals("Strike", galaxy().shipGroupRows().getFirst().fleet());
	}

	@Test
	void should_offer_ships_and_their_fleet_as_a_gift() {
		orbiting(green, SNAIL, 1, home);
		GiftOffer alone = facts().gift(new ShipSelection(snapshot(mice), 2)).orElseThrow();
		assertTrue(alone.text().startsWith("Give 2 x Mice away?"));
		assertEquals(List.of("Green (War)"), alone.recipients().stream().map(alone::label).toList());

		join(mice, "Strike");
		assertTrue(facts().gift(whole(mice)).orElseThrow().text().startsWith("Give Strike (3 ships) away?"));
		assertEquals(Optional.empty(), facts().gift(new ShipSelection(facts().groups().getLast(), 1)), "They aren't the player's");
	}

	@Test
	void should_send_a_fleet_at_the_speed_of_its_slowest_ships() {
		Mission alone = new Mission(game, mice, 3, home);
		join(mice, "Strike");
		join(orbiting(red, new ShipType("Slug", new Engines(1.0), new CargoBay(99.0)), 1, home), "Strike");

		Mission together = new Mission(game, "Strike", mice, home);

		assertEquals("Send Strike", together.title());
		assertFalse(together.target(other.planetId()).text().equals(alone.target(other.planetId()).text()));
	}

	private ShipSelection whole(ShipGroup member) {
		return facts().wholeFleet(snapshot(member)).orElseThrow();
	}

	private void join(ShipGroup group, String fleet) {
		game.give(new JoinFleet(red, group, fleet));
	}

	private FleetFacts fleetOf(ShipGroup group) {
		return facts().fleet(snapshot(group)).orElseThrow();
	}

	private ShipGroupSnapshot snapshot(ShipGroup group) {
		return galaxy().shipGroup(group.shipGroupId()).orElseThrow();
	}

	private ShipGroupFacts facts() {
		return new ShipGroupFacts(galaxy(), home.planetId());
	}

	private GalaxySnapshot galaxy() {
		return new GalaxySnapshot(game, generated.player());
	}

	private ShipGroup orbiting(Race owner, ShipType type, int ships, Planet planet) {
		ShipGroup group = new ShipGroup(owner, type, ships);
		game.shipGroups().orbit(group, planet);
		return group;
	}
}
