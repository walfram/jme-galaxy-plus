package galaxy.plus.snapshot;

import galaxy.GalaxyMap;
import galaxy.context.Approach;
import galaxy.context.Visibility;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;

/**
 * Unknown ships that come to a planet of the player, as one line of a table.
 *
 * @param planet      where they will arrive
 * @param destination name of this planet
 * @param goal        where this planet is
 * @param origin      name or number of the planet they come from
 * @param place       where they are now
 */
public record ApproachRow(PlanetId planet, String destination, Coordinates goal, String origin, Coordinates place, int turns, double speed, double mass) {

	ApproachRow(Approach approach, Visibility sight, GalaxyMap map) {
		this(approach.destination().planetId(), sight.nameOf(approach.destination()), approach.destination().coordinates(), sight.nameOf(approach.origin()),
				approach.place(), approach.turns(map), approach.speed(), approach.mass());
	}

	public String arrival() {
		return new Turns(turns).text();
	}
}
