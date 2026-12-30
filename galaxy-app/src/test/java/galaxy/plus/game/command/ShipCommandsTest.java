package galaxy.plus.game.command;

import galaxy.Tech;
import galaxy.cargo.Materials;
import galaxy.plus.snapshot.Goods;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.upgrade.HighestLevels;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipCommandsTest {
	private static final ShipType SNAIL = new ShipType("Snail", new Engines(1.0), new CargoBay(9.0));

	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();
	private final ShipCommands ships = new ShipCommands(turn);
	private final ShipGroupId snails = yard.build(SNAIL, 5);

	@Test
	void should_choose_the_loaded_ships_next() {
		yard.home().unloadMaterials(new Materials(100.0));

		ShipOutcome outcome = ships.load(snails, 2, Goods.MATERIALS);

		ShipGroupId loaded = assertInstanceOf(ShipOutcome.Stayed.class, outcome).ships();
		assertNotEquals(snails, loaded);
		assertEquals(2, yard.group(loaded).groupSize());
		assertTrue(yard.group(loaded).cargo().quantity() > 0.0);
		assertEquals(0.0, yard.group(snails).cargo().quantity());
		assertEquals(Optional.of("loading 2 x Snail"), turn.lastOrder());

		assertEquals(new ShipOutcome.Stayed(yard.homeId(), loaded), ships.unload(loaded, 2));
		assertEquals(0.0, yard.group(loaded).cargo().quantity());
	}

	@Test
	void should_upgrade_only_the_chosen_ships() {
		turn.race().research(Tech.ENGINES, 1.0);

		ShipOutcome outcome = ships.upgrade(snails, 1, new HighestLevels());

		ShipGroupId upgraded = assertInstanceOf(ShipOutcome.Stayed.class, outcome).ships();
		assertTrue(yard.group(upgraded).speed() > yard.group(snails).speed());
		assertEquals(4, yard.group(snails).groupSize());
	}

	@Test
	void should_join_equal_groups() {
		yard.build(SNAIL, 2);

		ships.joinEqual();

		assertEquals(1, turn.game().shipGroups().all().size());
		assertEquals(7, turn.game().shipGroups().all().getFirst().group().groupSize());
		assertEquals(Optional.of("joining equal groups"), turn.lastOrder());
	}

	@Test
	void should_change_nothing_if_refused() {
		assertInstanceOf(ShipOutcome.Refused.class, ships.unload(snails, 5), "They carry nothing");

		assertEquals(Optional.empty(), turn.lastOrder());
	}

	@Test
	void should_say_where_ships_were_that_are_gone() {
		assertEquals(new ShipOutcome.Gone(yard.homeId()), ships.scrap(snails, 2));
		assertEquals(3, yard.group(snails).groupSize());
		assertEquals(new ShipOutcome.Gone(yard.homeId()), ships.scrap(snails, 3));
		assertFalse(yard.exists(snails));

		turn.undo();
		assertEquals(new ShipOutcome.Gone(yard.homeId()), ships.give(snails, 3, yard.green().raceId()));
		assertEquals(Optional.of("giving 3 x Snail to Green"), turn.lastOrder());
	}

	@Test
	void should_send_a_part_and_let_it_stay_again() {
		assertEquals("Send 2 x Snail", ships.mission(snails, 2).title());
		assertEquals(Optional.empty(), ships.send(snails, 2, yard.colony().planetId()));
		assertEquals(3, yard.group(snails).groupSize());

		ShipGroupId sent = turn.game().shipGroups().launched().getFirst().group().shipGroupId();
		assertEquals(new ShipOutcome.Stayed(yard.homeId(), sent), ships.stay(sent));
		assertEquals(0, turn.game().shipGroups().launched().size());
	}
}
