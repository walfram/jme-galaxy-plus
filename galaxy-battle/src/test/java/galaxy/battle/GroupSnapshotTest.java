package galaxy.battle;

import galaxy.Race;
import galaxy.battle.report.GroupState;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.ship.CargoBay;
import galaxy.ship.Engines;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GroupSnapshotTest {

	@Test
	void should_name_the_cargo_kind() {
		assertEquals("COL", snapshot(new Colonists(1.0)).cargo());
		assertEquals("CAP", snapshot(new Capital(1.0)).cargo());
		assertEquals("MAT", snapshot(new Materials(1.0)).cargo());
		assertEquals("-", snapshot(new EmptyCargo()).cargo());
		assertEquals("-", snapshot(new Capital(0.0)).cargo());
	}

	private GroupState snapshot(Cargo cargo) {
		ShipType hauler = new ShipType("hauler", new Engines(2.0), new CargoBay(1.0));
		ShipGroup group = new ShipGroup(new ShipGroupId("Red-1"), new Race("Red"), hauler, 1, new TechLevels(), cargo);
		return new GroupSnapshot(new BattleGroup(0, group), true).state();
	}

}
