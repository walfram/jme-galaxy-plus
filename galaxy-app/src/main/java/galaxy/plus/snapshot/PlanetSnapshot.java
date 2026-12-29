package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;

import java.util.Map;
import java.util.Optional;

/**
 * What a player knows about a planet at one moment. It doesn't change when the planet does.
 *
 * @param owner  empty for a free planet
 * @param effort left this turn
 * @param output what it makes, if anything
 */
public record PlanetSnapshot(PlanetId id, String name, Coordinates coordinates, Optional<RaceId> owner,
							 double size, double resources, double population, double industry,
							 double colonists, double capital, double materials, double effort, Optional<PlanetOutput> output) {

	public PlanetSnapshot(Planet planet, Optional<Production> production) {
		this(
				planet.planetId(),
				planet.name(),
				planet.coordinates(),
				planet.owner().map(Race::raceId),
				planet.size().value(),
				planet.resources().value(),
				planet.population().value(),
				planet.industry().value(),
				planet.colonists().quantity(),
				planet.capital().quantity(),
				planet.materials().quantity(),
				planet.effort().value(),
				production.map(PlanetOutput::new)
		);
	}

	/**
	 * What can be loaded onto ships here.
	 */
	public Map<Goods, Double> stock() {
		return Map.of(Goods.COLONISTS, colonists, Goods.CAPITAL, capital, Goods.MATERIALS, materials);
	}

	public boolean belongsTo(RaceId race) {
		return owner.filter(race::equals).isPresent();
	}
}
