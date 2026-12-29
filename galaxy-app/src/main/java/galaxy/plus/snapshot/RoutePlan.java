package galaxy.plus.snapshot;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.race.RaceId;

/**
 * A cargo route the player wants to set.
 *
 * @param origin a planet of the race
 */
public record RoutePlan(GameContext game, Race race, Planet origin, Freight freight) {

	/**
	 * Every other planet can be chosen. A route to one that is too far away waits.
	 */
	public Mission mission() {
		SendingRange range = new SendingRange(race, game.planets(), game.map());
		return new Mission(
				"Cargo route: " + freight.label(),
				"Click on the planet to send them to every turn. Those with a green ring are within reach.",
				origin.planetId(),
				game.planets().all().stream().map(planet -> new Mission.Target(planet.planetId(), range.covers(planet), text(planet, range))).toList());
	}

	private String text(Planet planet, SendingRange range) {
		if (planet.equals(origin)) {
			return "The route starts here";
		}
		if (!range.covers(planet)) {
			return "Planet %s is too far away for now. The route would wait until you can reach it.".formatted(planet.name());
		}
		return planet.owner().filter(owner -> !owner.equals(race)).map(Race::raceId).map(owner -> foreign(planet, owner))
				.orElse("Planet %s is within reach".formatted(planet.name()));
	}

	private String foreign(Planet planet, RaceId owner) {
		return switch (freight) {
			case COLONISTS -> "Planet %s belongs to %s. Your colonists can't live there.".formatted(planet.name(), owner.value());
			case CAPITAL, MATERIALS -> "Planet %s belongs to %s, who would get the goods.".formatted(planet.name(), owner.value());
			case EMPTY_SHIPS -> "Planet %s belongs to %s".formatted(planet.name(), owner.value());
		};
	}
}
