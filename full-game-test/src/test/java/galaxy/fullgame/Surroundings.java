package galaxy.fullgame;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.InOrbit;
import galaxy.state.ShipGroupState;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * What a race finds on the map.
 */
final class Surroundings {
	private final GameContext game;
	private final Race race;

	Surroundings(GameContext game, Race race) {
		this.game = game;
		this.race = race;
	}

	Stream<Planet> free() {
		return new WholeMap(game).planets().stream().filter(planet -> planet.owner().isEmpty());
	}

	Stream<Planet> hostile() {
		return new WholeMap(game).planets().stream().filter(planet -> planet.owner().filter(race::atWarWith).isPresent());
	}

	Stream<Planet> own() {
		return game.planets().ownedBy(race).stream();
	}

	/**
	 * The planets the race can send ships to, those closest to the given one first.
	 */
	Stream<Planet> nearest(Planet from, Stream<Planet> planets) {
		SendingRange range = new SendingRange(race, game.planets(), game.map());
		return planets
				.filter(range::covers)
				.sorted(Comparator.comparingDouble(planet -> game.map().distance(from.coordinates(), planet.coordinates())));
	}

	/**
	 * The race's ship groups of this type that are in orbit.
	 */
	List<InOrbit> orbiting(ShipType type) {
		return game.shipGroups().orbiting().stream().filter(state -> isOwn(state, type)).toList();
	}

	/**
	 * All ships of the race of this type, wherever they are.
	 */
	int ships(ShipType type) {
		return new WholeMap(game).ships().stream()
				.filter(state -> isOwn(state, type))
				.map(ShipGroupState::group)
				.mapToInt(ShipGroup::groupSize)
				.sum();
	}

	/**
	 * Whether ships of the race are on their way to this planet.
	 */
	boolean isTarget(Planet planet) {
		return game.shipGroups().launched().stream().anyMatch(state -> isOwn(state) && state.destination().equals(planet))
				|| game.shipGroups().inHyperspace().stream().anyMatch(state -> isOwn(state) && state.destination().equals(planet));
	}

	private boolean isOwn(ShipGroupState state) {
		return state.group().owner().equals(race);
	}

	private boolean isOwn(ShipGroupState state, ShipType type) {
		return isOwn(state) && state.group().type().equals(type);
	}
}
