package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What a player sees of the galaxy at one moment. It stays the same when the game goes on. For now that is the whole
 * map, because there are no rules yet for what a player can see.
 *
 * @param turn    0 before the first turn has been played
 * @param isOver  whether the game has ended, so that no more turns can be played
 * @param winners empty as long as the game goes on, or if nobody has won it
 * @param player  the race the player controls
 * @param techLevels of the player, or empty if their race has left the game
 * @param races   all races that started the game, also those that have left it, so that each keeps its colour
 * @param mapSize length of each side of the map, which has (0, 0) in its middle
 * @param ships   all ship groups, wherever they are
 * @param hasEqualShips whether some ship groups of the player could be joined
 * @param routes  the cargo routes of the player; those of others are not known
 * @param standings the races that are still in the game
 */
public record GalaxySnapshot(int turn, boolean isOver, List<RaceId> winners, RaceId player, Optional<TechLevels> techLevels, List<RaceId> races, double mapSize, List<PlanetSnapshot> planets,
							 List<ShipGroupSnapshot> ships, boolean hasEqualShips, List<RouteSnapshot> routes, List<RaceSnapshot> standings) {

	public GalaxySnapshot {
		winners = List.copyOf(winners);
		races = List.copyOf(races);
		planets = List.copyOf(planets);
		ships = List.copyOf(ships);
		routes = List.copyOf(routes);
		standings = List.copyOf(standings);
	}

	/**
	 * @param races all races that started the game
	 */
	public GalaxySnapshot(GameContext game, RaceId player, List<RaceId> races) {
		this(
				game.turn().number(),
				game.victory().isOver(),
				game.victory().winners(),
				player,
				game.races().playing().stream().filter(race -> race.raceId().equals(player)).map(Race::techLevels).findFirst(),
				races,
				game.map().size(),
				game.planets().all().stream().map(planet -> new PlanetSnapshot(planet, game.productions().atPlanet(planet))).toList(),
				game.shipGroups().all().stream().map(state -> new ShipGroupSnapshot(state, game)).toList(),
				game.races().playing().stream().filter(race -> race.raceId().equals(player)).anyMatch(game.shipGroups()::hasEqual),
				game.races().playing().stream().filter(race -> race.raceId().equals(player))
						.flatMap(race -> game.planets().ownedBy(race).stream().flatMap(planet -> game.routes().from(planet).stream())
								.map(route -> new RouteSnapshot(route, new SendingRange(race, game.planets(), game.map()))))
						.toList(),
				game.races().playing().stream()
						.map(race -> new RaceSnapshot(race, game.races().playing().stream().filter(own -> own.raceId().equals(player)).findFirst(), game))
						.toList()
		);
	}

	/**
	 * A game that no race has left yet.
	 */
	public GalaxySnapshot(GameContext game, RaceId player) {
		this(game, player, game.races().playing().stream().map(Race::raceId).toList());
	}

	/**
	 * Whether the player can still do something in this game.
	 */
	public boolean takesOrders() {
		return !isOver && techLevels.isPresent();
	}

	/**
	 * Whether the player can join equal ship groups now.
	 */
	public boolean canJoinShips() {
		return takesOrders() && hasEqualShips;
	}

	/**
	 * How the game has ended for the player, or empty if they still play.
	 */
	public Optional<Ending> ending() {
		if (isOver) {
			return Optional.of(new Ending(this));
		}
		return techLevels.isPresent() ? Optional.empty() : Optional.of(new Ending(player));
	}

	/**
	 * How much of all votes the winners have, from 0 to 1. It is their share of the population.
	 */
	double shareOfWinners() {
		return planets.stream().filter(planet -> planet.owner().filter(winners::contains).isPresent()).mapToDouble(PlanetSnapshot::population).sum()
				/ planets.stream().filter(planet -> planet.owner().isPresent()).mapToDouble(PlanetSnapshot::population).sum();
	}

	/**
	 * @throws IllegalArgumentException if there is no such planet
	 */
	public PlanetSnapshot planet(PlanetId id) {
		return planets.stream().filter(planet -> planet.id().equals(id)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("There is no planet %s".formatted(id.value())));
	}

	public List<PlanetRow> planetRows() {
		return planets.stream().map(planet -> new PlanetRow(planet, planet.belongsTo(player))).toList();
	}

	/**
	 * The ship groups of the player, wherever they are.
	 */
	public List<ShipGroupRow> shipGroupRows() {
		return ships.stream().filter(group -> group.owner().equals(player))
				.map(group -> new ShipGroupRow(group, group.planet().map(this::planet).map(PlanetSnapshot::name)))
				.toList();
	}

	/**
	 * Empty if the group is no longer in the game.
	 */
	public Optional<ShipGroupSnapshot> shipGroup(ShipGroupId id) {
		return ships.stream().filter(group -> group.id().equals(id)).findFirst();
	}

	/**
	 * The ship groups at a planet, also those that leave it when the turn ends.
	 */
	public List<ShipGroupSnapshot> shipsAt(PlanetId id) {
		return ships.stream().filter(group -> group.isAt(id)).toList();
	}

	/**
	 * The largest planet of the player, if any is left.
	 */
	public Optional<PlanetSnapshot> home() {
		return planets.stream().filter(planet -> planet.belongsTo(player)).max(Comparator.comparingDouble(PlanetSnapshot::size));
	}
}
