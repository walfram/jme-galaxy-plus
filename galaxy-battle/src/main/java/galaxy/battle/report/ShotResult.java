package galaxy.battle.report;

/**
 * Outcome of one shot, as in OpenGS's {@code Shot.Result} (without capture, which isn't implemented).
 */
public enum ShotResult {
	/** The attack is too weak to ever get through the target's shields. */
	ALWAYS_SHIELDS("Shields", ProtocolLevel.ALL),
	/** The attack could have got through, but the roll failed. */
	SHIELDS("Shields", ProtocolLevel.MISSES),
	/** The target ship is destroyed. */
	DESTROYED("Destroyed", ProtocolLevel.HITS);

	private final String label;
	private final ProtocolLevel level;

	ShotResult(String label, ProtocolLevel level) {
		this.label = label;
		this.level = level;
	}

	/**
	 * The word used in the battle protocol.
	 */
	public String label() {
		return label;
	}

	/**
	 * The lowest protocol level that shows this result.
	 */
	public ProtocolLevel level() {
		return level;
	}
}
