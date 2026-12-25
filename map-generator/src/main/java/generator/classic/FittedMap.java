package generator.classic;

import galaxy.GalaxyMap;
import galaxy.Planet;
import galaxy.planet.Coordinates;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * The smallest square map, in whole units, that holds newly generated planets and leaves a margin. Because the
 * map wraps around, planets at opposite edges are neighbours: the margin is the least distance between them.
 */
final class FittedMap {
	private final List<Planet> placed;
	private final double margin;

	FittedMap(List<Planet> placed, double margin) {
		this.placed = List.copyOf(placed);
		this.margin = margin;
	}

	GalaxyMap map() {
		return new GalaxyMap(Math.ceil(Math.max(length(extent(Coordinates::x)), length(extent(Coordinates::y))) + margin));
	}

	/**
	 * The planets in the same order, moved together so that the middle of their area is the middle of the map.
	 */
	List<Planet> planets() {
		double middleX = middle(extent(Coordinates::x));
		double middleY = middle(extent(Coordinates::y));

		return placed.stream()
				.map(planet -> new Planet(
						planet.planetId(),
						new Coordinates(planet.coordinates().x() - middleX, planet.coordinates().y() - middleY),
						planet.size(),
						planet.resources(),
						planet.population(),
						planet.industry()
				))
				.toList();
	}

	private DoubleSummaryStatistics extent(ToDoubleFunction<Coordinates> axis) {
		return placed.stream().map(Planet::coordinates).mapToDouble(axis).summaryStatistics();
	}

	private double length(DoubleSummaryStatistics extent) {
		return extent.getMax() - extent.getMin();
	}

	private double middle(DoubleSummaryStatistics extent) {
		return (extent.getMin() + extent.getMax()) / 2.0;
	}
}
