package generator.classic;

import common.Deferred;
import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.*;
import generator.GeneratedPlanets;
import hex.grid.HexCell;
import hex.grid.Vector2d;
import jme3utilities.math.noise.Generator;
import random.WeightedDistribution;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.stream.IntStream;

public final class ClassicGeneratedPlanets implements GeneratedPlanets {

	private static final double MIN_HOMEWORLD_DISTANCE = 30.0;

	// distance from a daughter world to its homeworld
	private static final double MIN_DAUGHTER_DISTANCE = 5.0;
	private static final double MAX_DAUGHTER_DISTANCE = 10.0;
	private static final int DAUGHTERS_PER_RACE = 2;
	private static final int HOME_PLANETS_PER_RACE = 1 + DAUGHTERS_PER_RACE;

	private static final int MAX_ATTEMPTS = 1024;

	private final int raceCount;
	private final int planetRatio;
	private final long seed;
	private final WeightedDistribution<PlanetType> planetDistribution;
	private final Deferred<GeneratedPlanets> deferred;

	/**
	 * @param raceCount          at least 1
	 * @param planetRatio        planets per race, its homeworld and daughter worlds included; at least 3
	 * @param planetDistribution how often each type of free planet appears
	 */
	public ClassicGeneratedPlanets(int raceCount, int planetRatio, long seed, WeightedDistribution<PlanetType> planetDistribution) {
		if (raceCount < 1) {
			throw new IllegalArgumentException("raceCount must be at least 1, but is " + raceCount);
		}
		if (planetRatio < HOME_PLANETS_PER_RACE) {
			throw new IllegalArgumentException(
					"planetRatio must be at least " + HOME_PLANETS_PER_RACE + ", but is " + planetRatio);
		}
		this.raceCount = raceCount;
		this.planetRatio = planetRatio;
		this.seed = seed;
		this.planetDistribution = planetDistribution;
		this.deferred = new Deferred<>(this::generate);
	}

	public ClassicGeneratedPlanets(int raceCount, int planetRatio, long seed) {
		this(raceCount, planetRatio, seed, new ClassicPlanetDistribution());
	}

	@Override
	public GalaxyMap map() {
		return deferred.value().map();
	}

	@Override
	public List<Planet> allPlanets() {
		return deferred.value().allPlanets();
	}

	@Override
	public List<List<Planet>> homeworlds() {
		return deferred.value().homeworlds();
	}

	private GeneratedPlanets generate() {
		int planetCount = raceCount * planetRatio;
		Generator generator = new Generator(seed);
		Iterator<PlanetId> ids = new PlanetNumbers(planetCount, seed).shuffled().iterator();

		List<Planet> planets = new ArrayList<>(planetCount);

		List<HexCell> homeCells = new HexGridOrigins(raceCount, MIN_HOMEWORLD_DISTANCE).cells(generator);
		List<Vector2d> origins = homeCells.stream().map(cell -> cell.randomPoint(generator)).toList();

		OccupiedPoints occupied = new OccupiedPoints(origins);

		for (Vector2d origin : origins) {
			planets.add(homePlanet(ids.next(), origin, 1000.0));

			for (int i = 0; i < DAUGHTERS_PER_RACE; i++) {
				Vector2d point = daughterPoint(origin, occupied, generator);
				occupied.add(point);
				planets.add(homePlanet(ids.next(), point, 500.0));
			}
		}

		int remaining = planetCount - planets.size();
		List<PlanetType> types = new ArrayList<>();
		for (int i = 0; i < remaining; i++) {
			types.add(planetDistribution.pick(generator));
		}
		// the types that need the most space go first, while there is still room for them
		types.sort(Comparator.comparingDouble(PlanetType::minDistance).reversed());

		HexRegion region = new HexRegion(homeCells);
		for (PlanetType type : types) {
			Vector2d point = region.freePoint(occupied, type.minDistance(), generator);
			occupied.add(point);
			planets.add(type.generate(ids.next(), point, generator));
		}

		FittedMap fitted = new FittedMap(planets, largestMinDistance());
		List<Planet> moved = fitted.planets();
		return new Result(fitted.map(), moved, homeworlds(moved));
	}

	private double largestMinDistance() {
		return planetDistribution.items().stream()
				.mapToDouble(PlanetType::minDistance)
				.reduce(MIN_HOMEWORLD_DISTANCE, Math::max);
	}

	/**
	 * Each race's homeworld and daughter worlds, which were placed first, race by race.
	 */
	private List<List<Planet>> homeworlds(List<Planet> planets) {
		return IntStream.range(0, raceCount)
				.mapToObj(race -> List.copyOf(planets.subList(race * HOME_PLANETS_PER_RACE, (race + 1) * HOME_PLANETS_PER_RACE)))
				.toList();
	}

	private Planet homePlanet(PlanetId id, Vector2d point, double size) {
		return new Planet(
				id,
				new Coordinates(point.x(), point.y()),
				new Size(size),
				new Resources(10.0),
				new PopulationOf(size),
				new IndustryOf(size)
		);
	}

	private Vector2d daughterPoint(Vector2d homeworld, OccupiedPoints occupied, Generator generator) {
		for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
			double distance = generator.nextDouble(MIN_DAUGHTER_DISTANCE, MAX_DAUGHTER_DISTANCE);
			double angle = generator.nextDouble(0.0, 2.0 * Math.PI);

			Vector2d point = new Vector2d(
					homeworld.x() + distance * Math.cos(angle),
					homeworld.y() + distance * Math.sin(angle)
			);

			if (occupied.hasRoomAt(point, MIN_DAUGHTER_DISTANCE)) {
				return point;
			}
		}

		throw new IllegalStateException("No room for a daughter world near " + homeworld);
	}

	private record Result(GalaxyMap map, List<Planet> allPlanets, List<List<Planet>> homeworlds) implements GeneratedPlanets {
	}

}
