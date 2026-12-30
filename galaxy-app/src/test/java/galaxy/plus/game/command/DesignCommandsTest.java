package galaxy.plus.game.command;

import galaxy.plus.snapshot.ShipDesign;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DesignCommandsTest {
	private static final ShipType MICE = new ShipType("Mice", new Engines(1.0));

	private final PlayerShipyard yard = new PlayerShipyard();
	private final PlayerTurn turn = yard.turn();
	private final DesignCommands designs = new DesignCommands(turn);

	@Test
	void should_add_and_remove_a_design() {
		assertEquals(Optional.empty(), designs.define(MICE));
		assertEquals(List.of("Mice"), texts());
		assertTrue(designs.define(new ShipType("Mice", new Engines(2.0))).isPresent(), "The name is taken");

		assertEquals(Optional.empty(), designs.remove(MICE));
		assertEquals(List.of(), texts());

		turn.undo();
		assertEquals(List.of("Mice"), texts());
		assertEquals(Optional.of("designing Mice"), turn.lastOrder());
	}

	@Test
	void should_rename_a_design_with_its_ships() {
		ShipGroupId ships = yard.build(MICE, 3);

		assertEquals(Optional.empty(), designs.rename(MICE, " Rats "));

		assertEquals(List.of("Rats: 3 ships"), texts());
		assertEquals("Rats", yard.group(ships).type().name());
		assertEquals(Optional.of("renaming Mice"), turn.lastOrder());
	}

	@Test
	void should_say_why_a_design_stays_as_it_is() {
		yard.build(MICE, 3);

		assertTrue(designs.remove(MICE).isPresent(), "There are ships of it");
		assertTrue(designs.rename(MICE, " ").isPresent());

		assertEquals(List.of("Mice: 3 ships"), texts());
		assertEquals(Optional.empty(), turn.lastOrder());
	}

	private List<String> texts() {
		return designs.all().stream().map(ShipDesign::text).toList();
	}
}
