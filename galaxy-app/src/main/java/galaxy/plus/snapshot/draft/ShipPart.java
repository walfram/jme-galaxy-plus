package galaxy.plus.snapshot.draft;

/**
 * What a player can choose about a ship.
 */
public enum ShipPart {
	ENGINES("Engines", true), GUNS("Guns", false), CALIBER("Caliber", true), SHIELDS("Shields", true), CARGO("Cargo bay", true);

	private final String label;
	private final boolean decimals;

	ShipPart(String label, boolean decimals) {
		this.label = label;
		this.decimals = decimals;
	}

	public String label() {
		return label;
	}

	boolean accepts(String text) {
		return text.strip().matches(decimals ? "\\d{1,6}(\\.\\d{1,6})?" : "\\d{1,6}");
	}

	String hint() {
		return label + (decimals ? " must be a number, such as 0 or 12.5" : " must be a whole number");
	}
}
