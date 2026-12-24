package galaxy.battle.report;

import java.util.List;

/**
 * A race present at the battle.
 *
 * @param race     the race's id
 * @param inBattle whether it fought; a race that was only there to watch is a witness
 * @param enemies  ids of the races this race fired on, as OpenGS chooses them: those it is at war
 *                 with, and armed races at war with it
 */
public record BattleSide(String race, boolean inBattle, List<String> enemies) {
	public BattleSide {
		enemies = List.copyOf(enemies);
	}
}
