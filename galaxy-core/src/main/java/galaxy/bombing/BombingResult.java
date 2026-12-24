package galaxy.bombing;

/**
 * What a bombing did to a planet, as in OpenGS's {@code Bombing.Result} (without capture, which isn't
 * implemented).
 */
public enum BombingResult {
	/** The planet lost some of its population and industry. */
	DAMAGED,
	/** Nobody is left on the planet, and it has no owner. */
	WIPED
}
