package galaxy.players;

import galaxy.Planet;
import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.RaceVisibility;
import galaxy.context.SendingRange;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.state.InHyperspace;
import galaxy.state.InOrbit;
import galaxy.state.Launched;
import galaxy.state.ShipGroupState;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * What a race finds on the map, as far as it can see it.
 */
final class Surroundings {
	private final GameContext game;
	private final Race race;
	private final RaceVisibility sight;

	Surroundings(GameContext game, Race race) {
		this.game = game;
		this.race = race;
		this.sight = new RaceVisibility(race, game);
	}

	Stream<Planet> free() {
		return identified().filter(planet -> planet.owner().isEmpty());
	}

	Stream<Planet> hostile() {
		return identified().filter(planet -> planet.owner().filter(race::atWarWith).isPresent());
	}

	/**
	 * The planets the race knows nothing about but where they are.
	 */
	Stream<Planet> unidentified() {
		Set<Planet> known = sight.identified();
		return game.planets().all().stream().filter(planet -> !known.contains(planet));
	}

	private Stream<Planet> identified() {
		Set<Planet> known = sight.identified();
		return game.planets().all().stream().filter(known::contains);
	}

	/**
	 * The unidentified planets that no ships of the race are on their way to.
	 */
	Stream<Planet> unexplored() {
		return withoutTargets(unidentified());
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
	 * Those of them that are at own planets, and so aren't needed where they are.
	 */
	List<InOrbit> reserve(ShipType type) {
		return orbiting(type).stream().filter(state -> state.planet().owner().filter(race::equals).isPresent()).toList();
	}

	/**
	 * All ships of the race of this type, wherever they are.
	 */
	int ships(ShipType type) {
		return game.shipGroups().all().stream()
				.filter(state -> isOwn(state, type))
				.map(ShipGroupState::group)
				.mapToInt(ShipGroup::groupSize)
				.sum();
	}

	/**
	 * Those planets that no ships of the race are on their way to.
	 */
	Stream<Planet> withoutTargets(Stream<Planet> planets) {
		Set<Planet> targets = Stream.concat(
				game.shipGroups().launched().stream().filter(this::isOwn).map(Launched::destination),
				game.shipGroups().inHyperspace().stream().filter(this::isOwn).map(InHyperspace::destination)
		).collect(Collectors.toSet());
		return planets.filter(planet -> !targets.contains(planet));
	}

	private boolean isOwn(ShipGroupState state) {
		return state.group().owner().equals(race);
	}

	private boolean isOwn(ShipGroupState state, ShipType type) {
		return isOwn(state) && state.group().type().equals(type);
	}
}
