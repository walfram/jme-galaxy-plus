package galaxy.order;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Capital;
import galaxy.cargo.Materials;
import galaxy.context.GameContext;
import galaxy.ship.ShipGroup;

/**
 * Takes ships apart at a planet, which gets what is left of them. The better the race knows cargo technology,
 * the more of their mass becomes capital instead of materials. Port of OpenGS's {@code ScrapShipsToCapitals}.
 */
final class Scrap {
	private final Race race;
	private final Planet planet;

	Scrap(Race race, Planet planet) {
		this.race = race;
		this.planet = planet;
	}

	void takeApart(ShipGroup group, GameContext context) {
		double mass = group.type().mass() * group.groupSize();
		double materials = mass / Math.max(1.0, race.techLevels().cargo().rounded().value());

		planet.unloadCapital(new Capital(mass - materials));
		planet.unloadMaterials(new Materials(materials));
		planet.unloadMaterials(group.cargo().salvage());
		context.shipGroups().remove(group);
	}
}
