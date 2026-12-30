package galaxy.order;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.ship.Salvage;
import galaxy.ship.ShipGroup;

/**
 * Takes ships apart at a planet, which gets their {@link Salvage}.
 */
final class Scrap {
	private final Race race;
	private final Planet planet;

	Scrap(Race race, Planet planet) {
		this.race = race;
		this.planet = planet;
	}

	void takeApart(ShipGroup group, GameContext context) {
		Salvage salvage = group.salvage(race.techLevels());

		planet.unloadCapital(salvage.capital());
		planet.unloadMaterials(salvage.materials());
		context.shipGroups().remove(group);
	}
}
