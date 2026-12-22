package galaxy.battle.report;

/**
 * A ship group before and after the battle: a copy of what the report needs, so the report
 * doesn't change when the live group does, and can be saved as it is.
 *
 * @param index       position in {@link BattleReport#groups()}; shots and volleys refer to it
 * @param shipGroupId the live group's id
 * @param race        the owner's race id
 * @param design      the ship type
 * @param tech        the group's tech levels
 * @param cargo       cargo kind: {@code COL}, {@code CAP}, {@code MAT}, or {@code -} for none
 * @param cargoAmount cargo quantity, for the whole group
 * @param mass        mass of one ship, cargo included
 * @param offence     normalized attack used in the battle (log base 4)
 * @param defence     normalized defence used in the battle (log base 4)
 * @param before      ships before the battle
 * @param left        ships after the battle
 * @param inBattle    whether the group fought, or only watched
 */
public record GroupState(
		int index,
		String shipGroupId,
		String race,
		ShipDesign design,
		GroupTech tech,
		String cargo,
		double cargoAmount,
		double mass,
		double offence,
		double defence,
		int before,
		int left,
		boolean inBattle
) {
	public int lost() {
		return before - left;
	}

	/**
	 * A ship type as the battle saw it.
	 */
	public record ShipDesign(String name, double engines, int guns, double caliber, double shields, double cargo) {
	}

	/**
	 * Tech levels: drive, weapons, shields, cargo.
	 */
	public record GroupTech(double engines, double weapons, double shields, double cargo) {
	}
}
