package galaxy.plus.snapshot.ships;

import galaxy.cargo.Cargo;
import galaxy.plus.snapshot.Amount;
import galaxy.ship.TechLevels;

/**
 * What would be left if some ships were taken apart.
 *
 * @param materials for the planet, also those made of the cargo
 * @param capital   for the planet
 * @param colonists on board, who would be lost
 */
public record Scrapping(ShipSelection ships, double materials, double capital, double colonists) {

	/**
	 * @param reached the levels the player has researched; the higher the one for cargo, the more capital is left
	 */
	Scrapping(ShipSelection ships, TechLevels reached) {
		this(ships, Math.max(1.0, reached.cargo().rounded().value()));
	}

	private Scrapping(ShipSelection ships, double level) {
		this(
				ships,
				ships.parts().stream().mapToDouble(part -> new Remains(part).mass() / level + new Remains(part).cargo().salvage().quantity()).sum(),
				ships.parts().stream().mapToDouble(part -> new Remains(part).mass() * (1.0 - 1.0 / level)).sum(),
				ships.parts().stream().filter(part -> part.group().hold().hasColonists()).mapToDouble(part -> new Remains(part).cargo().quantity()).sum()
		);
	}

	private record Remains(ShipSelection.Part part) {

		double mass() {
			return part.group().design().mass() * part.ships();
		}

		Cargo cargo() {
			return part.group().hold().cargo().share((double) part.ships() / part.group().ships());
		}
	}

	public String text() {
		String left = capital > 0.0
				? "%s materials and %s capital".formatted(new Amount(materials).text(), new Amount(capital).text())
				: "%s materials".formatted(new Amount(materials).text());
		String lost = colonists > 0.0 ? " The %s colonists on board are lost.".formatted(new Amount(colonists).text()) : "";
		return "Scrap %s? The planet gets %s.%s".formatted(ships.text(), left, lost);
	}
}
