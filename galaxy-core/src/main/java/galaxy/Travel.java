package galaxy;

import galaxy.planet.Coordinates;

/**
 * How long ships need at a constant speed.
 */
public record Travel(GalaxyMap map, double speed) {

	public Travel {
		if (!(speed > 0.0)) {
			throw new IllegalArgumentException("Ships only travel with a speed above 0, but it is %s".formatted(speed));
		}
	}

	/**
	 * The turns until ships are at their destination, at least one. Agrees with how
	 * {@link galaxy.state.InHyperspace} moves them.
	 */
	public int turns(Coordinates from, Coordinates to) {
		return 1 + (int) Math.max(0.0, Math.floor((map.distance(from, to) - GalaxyConstants.ARRIVAL_DISTANCE) / speed));
	}
}
