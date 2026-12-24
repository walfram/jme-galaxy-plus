package galaxy.battle.report;

/**
 * One gun firing once.
 *
 * @param target index of the target group in {@link BattleReport#groups()}
 */
public record Shot(int target, ShotResult result) {
}
