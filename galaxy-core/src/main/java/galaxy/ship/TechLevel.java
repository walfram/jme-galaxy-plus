package galaxy.ship;

public record TechLevel(double value) {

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

	public TechLevel upgradedBy(double delta) {
		return new TechLevel(value + delta);
	}
}
