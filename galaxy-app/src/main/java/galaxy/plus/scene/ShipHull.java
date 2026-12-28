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
 * The hull of a ship: a cigar with few faces, 2 long, with its middle at (0, 0, 0) and its nose at +z. All ships look
 * the same for now.
 */
public final class ShipHull {
	private static final int SIDES = 8;
	private static final List<Ring> RINGS = List.of(
			new Ring(-1f, 0.12f), new Ring(-0.75f, 0.24f), new Ring(-0.3f, 0.3f), new Ring(0.35f, 0.28f), new Ring(0.75f, 0.17f));
	private static final Vector3f STERN = new Vector3f(0f, 0f, -1f);
	private static final Vector3f NOSE = new Vector3f(0f, 0f, 1f);

	public List<Face> faces() {
		return IntStream.range(0, SIDES).boxed().flatMap(this::side).toList();
	}

	private Stream<Face> side(int side) {
		Ring last = RINGS.getLast();
		return Stream.of(
				Stream.of(new TriangleFace(STERN, RINGS.getFirst().corner(side + 1), RINGS.getFirst().corner(side))),
				IntStream.range(1, RINGS.size()).mapToObj(i -> strip(RINGS.get(i - 1), RINGS.get(i), side)),
				Stream.of(new TriangleFace(last.corner(side), last.corner(side + 1), NOSE))
		).flatMap(faces -> faces);
	}

	private Face strip(Ring back, Ring front, int side) {
		return new QuadFace(back.corner(side), back.corner(side + 1), front.corner(side + 1), front.corner(side));
	}

	/**
	 * The corners of the hull at one place along its length.
	 */
	private record Ring(float z, float radius) {
		Vector3f corner(int number) {
			float angle = FastMath.TWO_PI * (number % SIDES) / SIDES;
			return new Vector3f(radius * FastMath.cos(angle), radius * FastMath.sin(angle), z);
		}
	}
}
