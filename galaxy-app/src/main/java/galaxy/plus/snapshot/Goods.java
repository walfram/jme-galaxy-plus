package galaxy.plus.snapshot;

import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.Materials;

/**
 * What a player can load onto ships.
 */
public enum Goods {
	COLONISTS("Colonists", new Colonists(1.0)), CAPITAL("Capital", new Capital(1.0)), MATERIALS("Materials", new Materials(1.0));

	private final String label;
	private final Cargo unit;

	Goods(String label, Cargo unit) {
		this.label = label;
		this.unit = unit;
	}

	public String label() {
		return label;
	}

	public Cargo cargo(double quantity) {
		return unit.share(quantity);
	}
}
