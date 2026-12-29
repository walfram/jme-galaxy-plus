package galaxy.players;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.order.SendPartOfGroup;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.state.InOrbit;

/**
 * Sends a scout to every planet in reach that the race can't see. It stays there to watch the planet, so that nothing has
 * to be remembered. If it is shot down, another one follows.
 */
final class Scouting implements Habit {
	private final Designs designs = new Designs();

	@Override
	public void act(GameContext game, Race race) {
		designs.defineIn(game, race);
		Surroundings surroundings = new Surroundings(game, race);
		for (InOrbit reserve : surroundings.reserve(designs.scout())) {
			// the last ship of the group takes the group with it
			surroundings.nearest(reserve.planet(), surroundings.unexplored())
					.limit(reserve.group().groupSize())
					.toList()
					.forEach(planet -> send(game, race, reserve.group(), reserve.planet(), planet));
		}
	}

	private void send(GameContext game, Race race, ShipGroup scouts, Planet from, Planet to) {
		ShipGroupId id = new ShipGroupId("%s-%d-scout-%s".formatted(race.raceId().value(), game.turn().number(), to.planetId().value()));
		game.give(new SendPartOfGroup(race, scouts, 1, id, from, to));
	}
}
