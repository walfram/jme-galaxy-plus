package galaxy.news;

import galaxy.Planet;
import galaxy.Race;

/**
 * Colonists of a race settled a free planet.
 */
public record PlanetSettled(Race race, Planet planet) implements TurnEvent {
}
