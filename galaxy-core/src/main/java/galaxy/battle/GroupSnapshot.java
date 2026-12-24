package galaxy.battle;

import galaxy.battle.report.GroupState;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

/**
 * Copies what the report needs from a group after the battle.
 */
final class GroupSnapshot {
	private final BattleGroup battleGroup;
	private final boolean inBattle;

	GroupSnapshot(BattleGroup battleGroup, boolean inBattle) {
		this.battleGroup = battleGroup;
		this.inBattle = inBattle;
	}

	GroupState state() {
		ShipGroup group = battleGroup.group();
		return new GroupState(
				battleGroup.index(),
				group.shipGroupId().value(),
				group.owner().raceId().value(),
				design(group.type()),
				tech(group.techLevels()),
				cargoKind(group.cargo()),
				group.cargo().quantity(),
				group.mass(),
				battleGroup.offence(),
				battleGroup.defence(),
				group.groupSize(),
				battleGroup.left(),
				inBattle
		);
	}

	private GroupState.ShipDesign design(ShipType type) {
		return new GroupState.ShipDesign(
				type.name(),
				type.engines().size(),
				type.weapons().guns(),
				type.weapons().caliber(),
				type.shields().size(),
				type.cargoBay().size()
		);
	}

	private GroupState.GroupTech tech(TechLevels levels) {
		return new GroupState.GroupTech(
				levels.engines().value(),
				levels.weapons().value(),
				levels.shields().value(),
				levels.cargo().value()
		);
	}

	private String cargoKind(Cargo cargo) {
		if (cargo.quantity() <= 0.0) {
			return "-";
		}
		return switch (cargo) {
			case Colonists ignored -> "COL";
			case Capital ignored -> "CAP";
			case Materials ignored -> "MAT";
			case EmptyCargo ignored -> "-";
		};
	}
}
