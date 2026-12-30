package galaxy.ship;

import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Materials;

/**
 * What a planet gets when ships are taken apart there. The better the race knows cargo technology, the more of their
 * mass becomes capital instead of materials. Port of OpenGS's {@code ScrapShipsToCapitals}.
 *
 * @param materials also those made of the cargo
 */
public record Salvage(Capital capital, Materials materials) {

	/**
	 * @param cargo   of all these ships together
	 * @param reached the levels the race has researched, not those of the ships
	 */
	public Salvage(ShipType type, int ships, Cargo cargo, TechLevels reached) {
		this(type.mass() * ships, type.mass() * ships / Math.max(1.0, reached.cargo().rounded().value()), cargo);
	}

	private Salvage(double mass, double materials, Cargo cargo) {
		this(new Capital(mass - materials), new Materials(materials).plus(cargo.salvage()));
	}
}
