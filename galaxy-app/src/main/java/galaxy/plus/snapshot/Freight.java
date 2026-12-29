package galaxy.plus.snapshot;

import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;

import java.util.stream.Stream;

/**
 * What a planet can send along a cargo route, in the order the routes are served.
 */
public enum Freight {
	COLONISTS("Colonists", new Colonists()), CAPITAL("Capital", new Capital()), MATERIALS("Materials", new Materials()), EMPTY_SHIPS("Empty ships", new EmptyCargo());

	private final String label;
	private final Cargo cargo;

	Freight(String label, Cargo cargo) {
		this.label = label;
		this.cargo = cargo;
	}

	/**
	 * What this kind of cargo is called here.
	 */
	public static Freight of(Cargo cargo) {
		return Stream.of(values()).filter(freight -> freight.cargo.isSameKindAs(cargo)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("No route is for %s".formatted(cargo)));
	}

	public String label() {
		return label;
	}

	/**
	 * Without a quantity.
	 */
	public Cargo cargo() {
		return cargo;
	}
}
