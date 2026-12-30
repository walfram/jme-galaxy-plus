package galaxy.plus.snapshot.draft;

import galaxy.plus.snapshot.ShipFigures;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import galaxy.ship.Weapons;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DesignDraftTest {
	private final DesignDraft draft = new DesignDraft().named("Scout").with(ShipPart.ENGINES, "4");

	@Test
	void should_be_the_design_that_was_typed() {
		DesignDraft cruiser = new DesignDraft().named(" Cruiser ").with(ShipPart.ENGINES, "49.5").with(ShipPart.GUNS, "2")
				.with(ShipPart.CALIBER, "20").with(ShipPart.SHIELDS, "18.5").with(ShipPart.CARGO, "1");

		assertEquals(new ShipType("Cruiser", new Engines(49.5), new Weapons(2, 20.0), new Shields(18.5), new CargoBay(1.0)), cruiser.design());
	}

	@Test
	void buttons_should_change_a_part_by_1_but_not_below_0() {
		assertEquals("5", draft.changed(ShipPart.ENGINES, 1).text(ShipPart.ENGINES));
		assertEquals("11", draft.with(ShipPart.ENGINES, "10").changed(ShipPart.ENGINES, 1).text(ShipPart.ENGINES));
		assertEquals("10", draft.with(ShipPart.ENGINES, "9").changed(ShipPart.ENGINES, 1).text(ShipPart.ENGINES));
		assertEquals("8.37", draft.with(ShipPart.ENGINES, "7.37").changed(ShipPart.ENGINES, 1).text(ShipPart.ENGINES));
		assertEquals("0", draft.with(ShipPart.ENGINES, "0.5").changed(ShipPart.ENGINES, -1).text(ShipPart.ENGINES));
		assertEquals("1", draft.with(ShipPart.GUNS, "many").changed(ShipPart.GUNS, 1).text(ShipPart.GUNS));
	}

	@Test
	void should_copy_the_parts_but_not_the_name() {
		ShipType source = new ShipType("Cruiser", new Engines(49.5), new Weapons(2, 20.0), new Shields(18.25), new CargoBay(1.0));

		DesignDraft copy = new DesignDraft(source);

		assertEquals("49.5", copy.text(ShipPart.ENGINES));
		assertEquals(source, copy.named("Cruiser").design());
		assertEquals("", copy.name());
	}

	@Test
	void should_say_what_is_wrong() {
		assertEquals(Optional.empty(), draft.problem());
		for (String wrong : List.of("", "x", "-1", "1e5", "NaN", "1,5", ".5")) {
			assertEquals(Optional.of("Engines must be a number, such as 0 or 12.5"), draft.with(ShipPart.ENGINES, wrong).problem(), wrong);
		}
		assertEquals(Optional.of("Guns must be a whole number"), draft.with(ShipPart.GUNS, "1.5").problem());
		assertEquals(Optional.of("Shields must be 0 or at least 1"), draft.with(ShipPart.SHIELDS, "0.5").problem());
		assertEquals(Optional.of("Give the design a name"), draft.named("  ").problem());
		assertEquals(Optional.of("A name can have at most 15 characters"), draft.named("x".repeat(16)).problem());
		assertEquals(Optional.of("A name can only have English letters, digits and common signs"), draft.named("\u041a\u0440\u0435\u0439").problem());
	}

	@Test
	void should_show_the_figures_of_any_draft() {
		ShipFigures drone = new ShipFigures(new DesignDraft().design(), new TechLevels(2.0, 1.0, 1.0, 1.0));
		assertEquals(1.0, drone.mass());
		assertEquals(40.0, drone.speed());

		ShipFigures nothing = new ShipFigures(new DesignDraft().with(ShipPart.ENGINES, "").design(), new TechLevels());
		assertEquals(new ShipFigures(0.0, 0.0, 0.0, 0.0, 0.0), nothing);
	}
}
