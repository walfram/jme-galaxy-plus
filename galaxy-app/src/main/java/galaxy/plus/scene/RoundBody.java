package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import shared.jme.mesh.Face;
import shared.jme.mesh.QuadFace;
import shared.jme.mesh.TriangleFace;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * A closed body with few faces around the z axis, such as a cigar or a barrel.
 *
 * @param sides around the axis
 * @param back  where the axis enters the body. The end is a point if this is behind the first ring, flat if it is at
 *              the ring, and hollow if it is in front of it
 * @param rings from back to front, with radii above 0
 * @param front where the axis leaves the body
 */
record RoundBody(int sides, float back, List<Ring> rings, float front) {

	RoundBody {
		rings = List.copyOf(rings);
	}

	List<Face> faces() {
		return facesAt(Vector3f.ZERO);
	}

	/**
	 * The same body somewhere else.
	 */
	List<Face> facesAt(Vector3f place) {
		return IntStream.range(0, sides).boxed().flatMap(side -> side(side, place)).toList();
	}

	private Stream<Face> side(int side, Vector3f place) {
		Ring first = rings.getFirst();
		Ring last = rings.getLast();
		return Stream.of(
				Stream.of(new TriangleFace(place.add(0f, 0f, back), corner(first, side + 1, place), corner(first, side, place))),
				IntStream.range(1, rings.size()).mapToObj(i -> strip(rings.get(i - 1), rings.get(i), side, place)),
				Stream.of(new TriangleFace(corner(last, side, place), corner(last, side + 1, place), place.add(0f, 0f, front)))
		).flatMap(faces -> faces);
	}

	private Face strip(Ring behind, Ring before, int side, Vector3f place) {
		return new QuadFace(corner(behind, side, place), corner(behind, side + 1, place), corner(before, side + 1, place), corner(before, side, place));
	}

	private Vector3f corner(Ring ring, int number, Vector3f place) {
		float angle = FastMath.TWO_PI * (number % sides) / sides;
		return place.add(ring.radius() * FastMath.cos(angle), ring.radius() * FastMath.sin(angle), ring.z());
	}

	/**
	 * How thick the body is at one place along its axis.
	 */
	record Ring(float z, float radius) {
	}
}
