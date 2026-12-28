package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.race.RaceId;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What a player sees of the galaxy at one moment. It stays the same when the game goes on. For now that is the whole
 * map, because there are no rules yet for what a player can see.
 *
 * @param player  the race the player controls
 * @param races   all races in the game
 * @param mapSize length of each side of the map, which has (0, 0) in its middle
 */
public record GalaxySnapshot(RaceId player, List<RaceId> races, double mapSize, List<PlanetSnapshot> planets) {

	public GalaxySnapshot {
		races = List.copyOf(races);
		planets = List.copyOf(planets);
	}

	public GalaxySnapshot(GameContext game, RaceId player) {
		this(
				player,
				game.races().playing().stream().map(Race::raceId).toList(),
				game.map().size(),
				game.planets().all().stream().map(PlanetSnapshot::new).toList()
		);
	}

	/**
	 * The largest planet of the player, if any is left.
	 */
	public Optional<PlanetSnapshot> home() {
		return planets.stream().filter(planet -> planet.belongsTo(player)).max(Comparator.comparingDouble(PlanetSnapshot::size));
	}
}
