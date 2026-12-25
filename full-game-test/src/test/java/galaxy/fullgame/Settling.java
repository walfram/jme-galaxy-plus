package galaxy.fullgame;

import galaxy.Planet;
import galaxy.Race;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.context.GameContext;
import galaxy.order.*;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipGroupId;
import galaxy.state.InOrbit;

import java.util.Optional;

/**
 * Takes colonists from full planets to the nearest free ones, one transport for each, and brings the transports back.
 */
final class Settling implements Habit {
	private static final double ENOUGH_COLONISTS = 5.0;

	private final Designs designs = new Designs();

	@Override
	public void act(GameContext game, Race race) {
		designs.defineIn(game, race);
		for (InOrbit state : new Surroundings(game, race).orbiting(designs.transport())) {
			ShipGroup transport = single(game, race, state);
			if (!(transport.cargo() instanceof EmptyCargo) && canUnloadAt(state.planet(), race)) {
				game.give(new UnloadShipGroup(race, transport));
			}
			if (transport.cargo() instanceof EmptyCargo) {
				load(game, race, transport, state.planet());
			} else {
				sendToFreePlanet(game, race, transport, state.planet());
			}
		}
	}

	/**
	 * One ship of the group. The others stay for the next turn.
	 */
	private ShipGroup single(GameContext game, Race race, InOrbit state) {
		if (state.group().groupSize() == 1) {
			return state.group();
		}
		ShipGroupId id = new ShipGroupId("%s-%d-%s".formatted(race.raceId().value(), game.turn().number(), state.group().shipGroupId().value()));
		game.give(new SplitShipGroup(race, state.group(), 1, id));
		return game.shipGroups().findById(id).orElseThrow();
	}

	private boolean canUnloadAt(Planet planet, Race race) {
		return planet.owner().isEmpty() || planet.owner().filter(race::equals).isPresent() && planet.colonists().quantity() <= 0.0;
	}

	private void load(GameContext game, Race race, ShipGroup transport, Planet planet) {
		Surroundings surroundings = new Surroundings(game, race);
		if (planet.owner().filter(race::equals).isPresent() && planet.colonists().quantity() >= ENOUGH_COLONISTS) {
			if (target(surroundings, planet).isPresent()) {
				game.give(new LoadShipGroup(race, transport, new Colonists(transport.availableCapacity())));
				sendToFreePlanet(game, race, transport, planet);
			}
			return;
		}
		surroundings.nearest(planet, surroundings.own().filter(own -> own.colonists().quantity() >= ENOUGH_COLONISTS))
				.findFirst()
				.ifPresent(home -> game.give(new SendShipGroup(race, transport, planet, home)));
	}

	private void sendToFreePlanet(GameContext game, Race race, ShipGroup transport, Planet from) {
		target(new Surroundings(game, race), from)
				.ifPresent(free -> game.give(new SendShipGroup(race, transport, from, free)));
	}

	private Optional<Planet> target(Surroundings surroundings, Planet from) {
		return surroundings.nearest(from, surroundings.free().filter(planet -> !surroundings.isTarget(planet))).findFirst();
	}
}
