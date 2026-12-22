package galaxy.ship;

public record TechLevel(double value) {

	public TechLevel() {
		this(1.0);
	}

	public TechLevel upgradedBy(double delta) {
		return new TechLevel(value + delta);
	}
}
