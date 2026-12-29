package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.context.GameContext;
import galaxy.context.Visibility;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;

import java.util.Optional;

/**
 * What a player knows about a planet at one moment. It doesn't change when the planet does.
 *
 * @param name    its number if the player doesn't know the name
 * @param details empty if the player can't see the planet, and so only knows where it is
 */
public record PlanetSnapshot(PlanetId id, String name, Coordinates coordinates, Optional<PlanetDetails> details) {

	PlanetSnapshot(Planet planet, Visibility sight, GameContext game) {
		this(
				planet.planetId(),
				sight.nameOf(planet),
				planet.coordinates(),
				Optional.of(planet).filter(sight::identifies).map(seen -> new PlanetDetails(seen, game.productions().atPlanet(seen)))
		);
	}

	public boolean isIdentified() {
		return details.isPresent();
	}

	/**
	 * Empty for a free planet, and if the player doesn't know whether it is free.
	 */
	public Optional<RaceId> owner() {
		return details.flatMap(PlanetDetails::owner);
	}

	public boolean belongsTo(RaceId race) {
		return owner().filter(race::equals).isPresent();
	}

	/**
	 * How large it looks. A planet the player can't see looks as small as possible.
	 */
	public double apparentSize() {
		return details.map(PlanetDetails::size).orElse(0.0);
	}
}
