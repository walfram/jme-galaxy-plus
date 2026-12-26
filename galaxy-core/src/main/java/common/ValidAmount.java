package common;

/**
 * How much there is of something. It can't be negative, infinite or NaN, so one that exists is always valid.
 *
 * @param what what it is, for the error message
 */
public record ValidAmount(String what, double value) {

	/**
	 * @throws IllegalArgumentException if there can't be such an amount
	 */
	public ValidAmount {
		// "not at least 0" also catches NaN
		if (!(value >= 0.0) || Double.isInfinite(value)) {
			throw new IllegalArgumentException("%s must be a number from 0, but is %s".formatted(what, value));
		}
	}
}
