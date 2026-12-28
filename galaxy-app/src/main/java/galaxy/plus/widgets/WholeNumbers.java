package galaxy.plus.widgets;

import com.simsilica.lemur.SequenceModels;

/**
 * The numbers from a lowest to a highest one, for a spinner. It stops at both ends.
 */
public final class WholeNumbers extends SequenceModels.AbstractSequence<Integer> {
	private final int lowest;
	private final int highest;
	private int current;

	public WholeNumbers(int lowest, int highest, int current) {
		this.lowest = lowest;
		this.highest = highest;
		this.current = Math.clamp(current, lowest, highest);
	}

	@Override
	public Integer getObject() {
		return current;
	}

	@Override
	public void setObject(Integer number) {
		int allowed = Math.clamp(number, lowest, highest);
		if (allowed != current) {
			current = allowed;
			incrementVersion();
		}
	}

	@Override
	public Integer getNextObject() {
		return Math.min(current + 1, highest);
	}

	@Override
	public Integer getPreviousObject() {
		return Math.max(current - 1, lowest);
	}
}
