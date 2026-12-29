package galaxy.plus.snapshot;

import galaxy.context.Route;
import galaxy.context.SendingRange;
import galaxy.planet.PlanetId;

/**
 * A cargo route of the player at one moment.
 *
 * @param isInReach whether ships can go there now; otherwise the route waits
 */
public record RouteSnapshot(PlanetId source, Freight freight, PlanetId destination, boolean isInReach) {

	RouteSnapshot(Route route, SendingRange range) {
		this(route.source().planetId(), Freight.of(route.cargo()), route.destination().planetId(), range.covers(route.destination()));
	}
}
