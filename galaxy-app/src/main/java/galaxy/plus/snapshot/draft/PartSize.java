package galaxy.plus.snapshot.draft;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * The size of a ship part, or the share of a tech in a science, written the way a player would type it, such as "12.5".
 */
record PartSize(double value) {
	// as many as a player can type
	private static final int DECIMALS = 6;

	String text() {
		return new BigDecimal(value).setScale(DECIMALS, RoundingMode.HALF_EVEN).stripTrailingZeros().toPlainString();
	}
}
