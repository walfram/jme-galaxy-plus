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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FleetCommandsTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));
	private static final ShipType SNAIL = new ShipType("Snail", new Engines(1.0), new CargoBay(9.0));

	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();
	private final FleetCommands fleets = new FleetCommands(turn);
	private final ShipGroupId mice = yard.build(MICE, 5);
	private final ShipGroupId snails = yard.build(SNAIL, 2);

	@Test
	void should_start_a_fleet_with_a_whole_group() {
		assertEquals(stayed(mice), fleets.start(mice, 5, " Strike "));

		assertEquals(Optional.of("Strike"), fleetOf(mice));
		assertEquals(Optional.of("5 x Mice joining Strike"), turn.lastOrder());
	}

	@Test
	void should_choose_the_ships_that_were_split_off_next() {
		ShipGroupId joined = ships(fleets.start(mice, 2, "Strike"));

		assertNotEquals(mice, joined);
		assertEquals(2, yard.group(joined).groupSize());
		assertEquals(Optional.of("Strike"), fleetOf(joined));
		assertEquals(3, yard.group(mice).groupSize());
		assertEquals(Optional.empty(), fleetOf(mice));

		ShipGroupId separated = ships(fleets.leave(joined, 1));
		assertEquals(Optional.empty(), fleetOf(separated));
		assertEquals(Optional.of("Strike"), fleetOf(joined));
		assertEquals(stayed(joined), fleets.leave(joined, 1));
		assertEquals(Optional.empty(), fleetOf(joined));
	}

	@Test
	void should_refuse_a_name_that_is_taken_or_blank() {
		fleets.start(mice, 5, "Strike");

		assertEquals(new ShipOutcome.Refused("There already is a fleet Strike"), fleets.start(snails, 2, "Strike"));
		assertInstanceOf(ShipOutcome.Refused.class, fleets.start(snails, 2, " "));
		assertInstanceOf(ShipOutcome.Refused.class, fleets.rename(mice, " "));

		assertEquals(Optional.empty(), fleetOf(snails));
		assertEquals(Optional.of("5 x Mice joining Strike"), turn.lastOrder(), "Refused orders can't be taken back");
	}

	@Test
	void should_rename_merge_and_break_up() {
		fleets.start(mice, 5, "Strike");
		fleets.start(snails, 2, "Supply");

		assertEquals(stayed(mice), fleets.rename(mice, "Raid"));
		assertEquals(Optional.of("Raid"), fleetOf(mice));
		assertEquals(stayed(mice), fleets.merge(mice, "Supply"));
		assertEquals(Optional.of("Supply"), fleetOf(mice));
		assertEquals(stayed(snails), fleets.breakUp(snails));
		assertEquals(Optional.empty(), fleetOf(mice));
		assertEquals(Optional.empty(), fleetOf(snails));
	}

	@Test
	void should_load_and_unload() {
		yard.home().unloadMaterials(new Materials(100.0));
		fleets.start(snails, 2, "Supply");

		assertEquals(stayed(snails), fleets.load(snails, Goods.MATERIALS));
		assertTrue(yard.group(snails).cargo().quantity() > 0.0);
		assertEquals(stayed(snails), fleets.unload(snails));
		assertEquals(0.0, yard.group(snails).cargo().quantity());
	}

	@Test
	void should_upgrade_the_whole_fleet() {
		fleets.start(mice, 5, "Strike");
		double before = yard.group(mice).speed();
		turn.race().research(Tech.ENGINES, 1.0);

		assertEquals(stayed(mice), fleets.upgrade(mice, new HighestLevels()));

		assertTrue(yard.group(mice).speed() > before);
	}

	@Test
	void should_say_where_ships_were_that_are_gone() {
		fleets.start(mice, 5, "Strike");
		fleets.start(snails, 2, "Supply");

		assertEquals(new ShipOutcome.Gone(yard.homeId()), fleets.scrap(mice));
		assertFalse(yard.exists(mice));
		assertEquals(new ShipOutcome.Gone(yard.homeId()), fleets.give(snails, yard.green().raceId()));
		assertEquals(yard.green(), yard.group(snails).owner());

		turn.undo();
		turn.undo();
		assertEquals(Optional.of("Strike"), fleetOf(mice));
		assertEquals(turn.race(), yard.group(snails).owner());
	}

	@Test
	void should_send_the_whole_fleet() {
		fleets.start(mice, 5, "Strike");
		fleets.join(snails, 2, "Strike");
		assertEquals("Send Strike", fleets.mission(snails).title());

		assertEquals(Optional.empty(), fleets.send(mice, yard.colony().planetId()));

		assertEquals(2, turn.game().shipGroups().launched().size());
		assertEquals(Optional.of("sending Strike"), turn.lastOrder());
		// they can still be called back
		assertEquals(stayed(snails), new ShipCommands(turn).stay(snails));
		assertEquals(0, turn.game().shipGroups().launched().size());
	}

	@Test
	void should_need_a_fleet() {
		assertThrows(IllegalStateException.class, () -> fleets.breakUp(mice));
		assertEquals(Optional.empty(), turn.lastOrder());
	}

	private Optional<String> fleetOf(ShipGroupId id) {
		return turn.game().shipGroups().fleetOf(yard.group(id));
	}

	private ShipOutcome stayed(ShipGroupId id) {
		return new ShipOutcome.Stayed(yard.homeId(), id);
	}

	private ShipGroupId ships(ShipOutcome outcome) {
		return assertInstanceOf(ShipOutcome.Stayed.class, outcome).ships();
	}
}
