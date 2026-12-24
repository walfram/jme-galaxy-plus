package galaxy.battle.report;

/**
 * How much of the battle protocol a reader sees, as in OpenGS's {@code BATTLEPROTOCOL} race option.
 * <p>
 * Only used when printing: a {@link BattleReport} always holds every shot.
 */
public enum ProtocolLevel {
	/** No protocol at all. */
	OFF,
	/** Only shots that destroyed their target. */
	HITS,
	/** Also shots stopped by shields that could have got through. */
	MISSES,
	/** Every shot, including those that could never get through. */
	ALL;

	public static final ProtocolLevel DEFAULT = MISSES;

	public boolean shows(ShotResult result) {
		return result.level().ordinal() <= ordinal();
	}
}
