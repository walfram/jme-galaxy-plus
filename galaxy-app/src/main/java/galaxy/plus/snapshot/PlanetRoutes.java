package galaxy.plus.snapshot;

import galaxy.planet.PlanetId;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The cargo routes that start at a planet of the player: a line for everything it can send, also if it doesn't.
 *
 * @param note what the player should know about them
 */
public record PlanetRoutes(List<Line> lines, String note) {
	private static final String USUAL = "Every turn, ships here with engines and a cargo bay take along all they can hold. "
			+ "To get them back, set a route for empty ships at the other end.";

	public PlanetRoutes {
		lines = List.copyOf(lines);
	}

	public PlanetRoutes(GalaxySnapshot galaxy, PlanetId planet) {
		this(galaxy, galaxy.routes().stream().filter(route -> route.source().equals(planet)).toList());
	}

	private PlanetRoutes(GalaxySnapshot galaxy, List<RouteSnapshot> routes) {
		this(
				Stream.of(Freight.values())
						.map(freight -> new Line(freight, routes.stream().filter(route -> route.freight() == freight).findFirst()
								.map(route -> galaxy.planet(route.destination()).name())))
						.toList(),
				routes.stream().filter(route -> !route.isInReach()).findFirst()
						.map(route -> "Planet %s is too far away for now, so the route there waits.".formatted(galaxy.planet(route.destination()).name()))
						.orElse(USUAL)
		);
	}

	/**
	 * @param destination name of the planet, or empty if there is no such route
	 */
	public record Line(Freight freight, Optional<String> destination) {
	}
}
