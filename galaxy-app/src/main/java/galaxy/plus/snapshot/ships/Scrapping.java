package galaxy.plus.snapshot.ships;

import galaxy.plus.snapshot.Amount;
import galaxy.ship.Salvage;
import galaxy.ship.TechLevels;

import java.util.List;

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
		this(ships, ships.parts().stream().map(part -> new Salvage(part.group().design(), part.ships(), part.cargo(), reached)).toList());
	}

	private Scrapping(ShipSelection ships, List<Salvage> remains) {
		this(
				ships,
				remains.stream().mapToDouble(salvage -> salvage.materials().quantity()).sum(),
				remains.stream().mapToDouble(salvage -> salvage.capital().quantity()).sum(),
				ships.parts().stream().filter(part -> part.group().hold().hasColonists()).mapToDouble(part -> part.cargo().quantity()).sum()
		);
	}

	public String text() {
		String left = capital > 0.0
				? "%s materials and %s capital".formatted(new Amount(materials).text(), new Amount(capital).text())
				: "%s materials".formatted(new Amount(materials).text());
		String lost = colonists > 0.0 ? " The %s colonists on board are lost.".formatted(new Amount(colonists).text()) : "";
		return "Scrap %s? The planet gets %s.%s".formatted(ships.text(), left, lost);
	}
}
