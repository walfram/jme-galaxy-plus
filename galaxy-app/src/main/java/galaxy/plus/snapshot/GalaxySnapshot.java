package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.context.GameContext;
import galaxy.context.SendingRange;
import galaxy.context.Visibility;
import galaxy.planet.Coordinates;
import galaxy.planet.PlanetId;
import galaxy.race.RaceId;
import galaxy.ship.ShipGroupId;
import galaxy.ship.TechLevels;
import galaxy.victory.RequiredShare;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * What a player sees of the galaxy at one moment. It stays the same when the game goes on.
 *
 * @param turn    0 before the first turn has been played
 * @param isOver  whether the game has ended, so that no more turns can be played
 * @param winners empty as long as the game goes on, or if nobody has won it
 * @param shareNeeded the share of all votes needed to win, or empty if nobody can win
 * @param player  the race the player controls
 * @param techLevels of the player, or empty if their race has left the game
 * @param races   all races that started the game, also those that have left it, so that each keeps its colour
 * @param mapSize length of each side of the map, which has (0, 0) in its middle
 * @param planets all of them, but only some with details
 * @param ships   the ship groups the player knows everything about: their own, and those at planets they see
 * @param approaches unknown ships that come to planets of the player
 * @param unidentified where other unknown ships are
 * @param hasEqualShips whether some ship groups of the player could be joined
 * @param sciences of the player, sorted by name
 * @param routes  the cargo routes of the player; those of others are not known
 * @param standings the races that are still in the game
 */
public record GalaxySnapshot(int turn, boolean isOver, List<RaceId> winners, Optional<RequiredShare> shareNeeded, RaceId player, Optional<TechLevels> techLevels, List<RaceId> races, double mapSize, List<PlanetSnapshot> planets,
							 List<ShipGroupSnapshot> ships, List<ApproachRow> approaches, List<Coordinates> unidentified, boolean hasEqualShips, List<ScienceRow> sciences, List<RouteSnapshot> routes, List<RaceSnapshot> standings) {

	public GalaxySnapshot {
		winners = List.copyOf(winners);
		races = List.copyOf(races);
		planets = List.copyOf(planets);
		ships = List.copyOf(ships);
		approaches = List.copyOf(approaches);
		unidentified = List.copyOf(unidentified);
		sciences = List.copyOf(sciences);
		routes = List.copyOf(routes);
		standings = List.copyOf(standings);
	}

	/**
	 * @param races all races that started the game
	 */
	public GalaxySnapshot(GameContext game, RaceId player, List<RaceId> races) {
		this(game, player, new PlayerSight(game, player).race(), new PlayerSight(game, player).visibility(), races);
	}

	private GalaxySnapshot(GameContext game, RaceId player, Optional<Race> own, Visibility sight, List<RaceId> races) {
		this(
				game.turn().number(),
				game.victory().isOver(),
				game.victory().winners(),
				game.victory().shareNeeded(),
				player,
				own.map(Race::techLevels),
				races,
				game.map().size(),
				game.planets().all().stream().map(planet -> new PlanetSnapshot(planet, sight, game)).toList(),
				sight.ships().stream().map(state -> new ShipGroupSnapshot(state, player, sight, game)).toList(),
				sight.approaches().stream().map(approach -> new ApproachRow(approach, sight, game.map())).toList(),
				sight.unidentified(),
				own.filter(game.shipGroups()::hasEqual).isPresent(),
				own.stream().flatMap(race -> race.sciences().all().stream().map(science -> new ScienceRow(science, race, game))).toList(),
				own.stream()
						.flatMap(race -> game.planets().ownedBy(race).stream().flatMap(planet -> game.routes().from(planet).stream())
								.map(route -> new RouteSnapshot(route, new SendingRange(race, game.planets(), game.map()))))
						.toList(),
				game.races().playing().stream()
						.map(race -> new RaceSnapshot(race, own, game))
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
	 * How much of all votes the winners have, from 0 to 1.
	 */
	double shareOfWinners() {
		return standings.stream().filter(race -> winners.contains(race.id())).mapToDouble(RaceSnapshot::votes).sum()
				/ standings.stream().mapToDouble(RaceSnapshot::votes).sum();
	}

	/**
	 * @throws IllegalArgumentException if there is no such planet
	 */
	public PlanetSnapshot planet(PlanetId id) {
		return planets.stream().filter(planet -> planet.id().equals(id)).findFirst()
				.orElseThrow(() -> new IllegalArgumentException("There is no planet %s".formatted(id.value())));
	}

	/**
	 * The planets the player can see.
	 */
	public List<PlanetRow> planetRows() {
		return planets.stream().flatMap(planet -> planet.details().stream().map(details -> new PlanetRow(planet.id(), planet.name(), details, planet.belongsTo(player)))).toList();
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
	 * The names of the player's fleets, wherever they are.
	 */
	public List<String> fleets() {
		return ships.stream().flatMap(group -> group.fleet().stream()).distinct().toList();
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
		return planets.stream().filter(planet -> planet.belongsTo(player)).max(Comparator.comparingDouble(PlanetSnapshot::apparentSize));
	}
}
