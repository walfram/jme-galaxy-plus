package galaxy.plus.scene;

import com.jme3.math.Vector3f;
import galaxy.GalaxyMap;
import galaxy.planet.Coordinates;

import java.util.List;
import java.util.stream.Stream;

/**
 * The shorter way between two places of the map, which may lead over its edge.
 */
public record MapPath(GalaxyMap map, Coordinates from, Coordinates to) {

	/**
	 * Over the edge, the way leaves on one side and comes back on the other, so there are two legs then.
	 */
	public List<Leg> legs() {
		return Stream.of(new Leg(from, map.seenFrom(from, to)), new Leg(map.seenFrom(to, from), to)).distinct().toList();
	}

	public Vector3f direction() {
		Leg first = legs().getFirst();
		return first.end().subtract(first.start()).normalizeLocal();
	}

	public record Leg(Coordinates from, Coordinates to) {

		public Vector3f start() {
			return new MapPosition(from).vector();
		}

		public Vector3f end() {
			return new MapPosition(to).vector();
		}
	}
}
