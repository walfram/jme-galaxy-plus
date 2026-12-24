package galaxy.bombing;

import galaxy.Planet;

/**
 * What was on a planet at one moment. It doesn't change when the planet does.
 */
public record PlanetCondition(double population, double industry, double capital, double materials, double colonists) {

	public PlanetCondition(Planet planet) {
		this(
				planet.population().value(),
				planet.industry().value(),
				planet.capital().quantity(),
				planet.materials().quantity(),
				planet.colonists().quantity()
		);
	}
}
