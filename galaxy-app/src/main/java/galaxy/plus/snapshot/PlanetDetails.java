package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Production;
import galaxy.Race;
import galaxy.race.RaceId;

import java.util.Map;
import java.util.Optional;

/**
 * What only those know about a planet who own it or have ships there.
 *
 * @param owner  empty for a free planet
 * @param effort left this turn
 * @param output what it makes, if anything
 */
public record PlanetDetails(Optional<RaceId> owner, double size, double resources, double population, double industry,
							double colonists, double capital, double materials, double effort, Optional<PlanetOutput> output) {

	PlanetDetails(Planet planet, Optional<Production> production) {
		this(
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
}
