package galaxy.plus.snapshot;

import java.util.Locale;

/**
 * A number as the player reads it, with two decimals as in OpenGS.
 */
public record Amount(double value) {

	public String text() {
		return String.format(Locale.ROOT, "%.2f", value);
	}
}
