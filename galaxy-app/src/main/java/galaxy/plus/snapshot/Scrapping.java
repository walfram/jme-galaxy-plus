package galaxy.plus.snapshot;

import galaxy.cargo.Cargo;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;

/**
 * What would be left if some ships of a group were taken apart.
 *
 * @param materials for the planet, also those made of the cargo
 * @param capital   for the planet
 * @param colonists on board, who would be lost
 */
public record Scrapping(ShipGroupId group, int ships, String design, double materials, double capital, double colonists) {

	/**
	 * @param reached the levels the player has researched; the higher the one for cargo, the more capital is left
	 */
	Scrapping(ShipGroupSnapshot group, int ships, TechLevels reached) {
		this(group, ships, group.design().mass() * ships, Math.max(1.0, reached.cargo().rounded().value()),
				group.hold().cargo().share((double) ships / group.ships()), group.hold().hasColonists());
	}

	private Scrapping(ShipGroupSnapshot group, int ships, double mass, double level, Cargo cargo, boolean hasColonists) {
		this(group.id(), ships, group.design().name(), mass / level + cargo.salvage().quantity(), mass - mass / level, hasColonists ? cargo.quantity() : 0.0);
	}

	public String text() {
		String left = capital > 0.0
				? "%s materials and %s capital".formatted(new Amount(materials).text(), new Amount(capital).text())
				: "%s materials".formatted(new Amount(materials).text());
		String lost = colonists > 0.0 ? " The %s colonists on board are lost.".formatted(new Amount(colonists).text()) : "";
		return "Scrap %d x %s? The planet gets %s.%s You can't undo this.".formatted(ships, design, left, lost);
	}
}
