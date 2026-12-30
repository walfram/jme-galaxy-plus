package galaxy.plus.snapshot;

import java.util.Locale;

/**
 * A share as the player reads it, such as "66.7%".
 *
 * @param share from 0 to 1
 */
public record Percent(double share) {

	public String text() {
		return String.format(Locale.ROOT, "%.1f%%", 100.0 * share);
	}
}
