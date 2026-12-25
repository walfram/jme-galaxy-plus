package galaxy.victory;

import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * The share of all votes a winner must have more than, such as 0.5 for half of them.
 */
public record RequiredShare(double value) {
	public RequiredShare {
		if (!(value > 0.0 && value < 1.0)) {
			throw new IllegalArgumentException("The share of votes needed to win must be above 0 and below 1, but is " + value);
		}
	}

	public boolean isExceededBy(double votes, double total) {
		return votes > total * value;
	}

	public void serializeTo(ObjectNode target) {
		target.put("share", value);
	}
}
