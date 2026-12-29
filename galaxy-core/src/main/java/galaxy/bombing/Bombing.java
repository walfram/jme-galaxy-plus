package galaxy.bombing;

import galaxy.Planet;
import galaxy.Race;

/**
 * One race's bombing of a planet.
 *
 * @param owner  who owned the planet before; a planet that was wiped out has no owner anymore
 * @param bomber the race that bombed it
 * @param damage the damage of all its ship groups together
 * @param before the planet just before this bombing
 * @param after  the planet just after it, before another race bombed it too
 */
public record Bombing(Planet planet, Race owner, Race bomber, double damage, PlanetCondition before, PlanetCondition after, BombingResult result) {
}
