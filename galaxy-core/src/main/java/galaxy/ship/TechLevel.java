package galaxy.ship;

import common.ValidAmount;

public record TechLevel(double value) {

	public TechLevel {
		value = new ValidAmount("Tech level", value).value();
	}

	public TechLevel() {
		this(1.0);
	}

	/**
	 * Rounded to two decimals, half to even, as OpenGS does for tech levels fitted to ships.
	 */
	public TechLevel rounded() {
		return new TechLevel(Math.rint(value * 100.0) / 100.0);
	}

	public TechLevel max(TechLevel other) {
		return new TechLevel(Math.max(value, other.value()));
	}

	/**
	 * The level reached when only a share of the effort for the whole upgrade is spent, rounded.
	 * Raising a level gets cheaper the higher it already is, so half the effort gives less than half the
	 * levels. Never lower than this level.
	 */
	public TechLevel partlyUpgradedTo(TechLevel target, double share) {
		if (value <= 0.0) {
			return this;
		}
		return max(new TechLevel(1.0 / ((1.0 - share) / value + share / target.value())).rounded());
	}

	public TechLevel upgradedBy(double delta) {
		return new TechLevel(value + delta);
	}
}
