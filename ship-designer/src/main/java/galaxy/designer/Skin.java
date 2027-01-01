package galaxy.designer;

import com.jme3.math.Vector3f;
import shared.jme.mesh.Face;
import shared.jme.mesh.QuadFace;
import shared.jme.mesh.TriangleFace;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Flat faces stretched over outlines, as the skin of a boat is over its ribs. The faces look outwards if each outline
 * runs counterclockwise for someone who looks back at it from the next one.
 *
 * @param outlines at least two, each with the same number of corners
 */
record Skin(List<List<Vector3f>> outlines) {

	Skin {
		outlines = List.copyOf(outlines);
	}

	/**
	 * With both ends closed.
	 */
	List<Face> closed() {
		return Stream.of(start(), sides(), end()).flatMap(List::stream).toList();
	}

	/**
	 * Without the ends.
	 */
	List<Face> sides() {
		return IntStream.range(1, outlines.size()).boxed()
				.flatMap(i -> strip(outlines.get(i - 1), outlines.get(i)))
				.toList();
	}

	List<Face> start() {
		List<Vector3f> outline = outlines.getFirst();
		Vector3f middle = middle(outline);
		return corners(outline).<Face>mapToObj(i -> new TriangleFace(middle, next(outline, i), outline.get(i))).toList();
	}

	List<Face> end() {
		List<Vector3f> outline = outlines.getLast();
		Vector3f middle = middle(outline);
		return corners(outline).<Face>mapToObj(i -> new TriangleFace(outline.get(i), next(outline, i), middle)).toList();
	}

	private Stream<Face> strip(List<Vector3f> from, List<Vector3f> to) {
		return corners(from).mapToObj(i -> new QuadFace(from.get(i), next(from, i), next(to, i), to.get(i)));
	}

	private IntStream corners(List<Vector3f> outline) {
		return IntStream.range(0, outline.size());
	}

	private Vector3f next(List<Vector3f> outline, int corner) {
		return outline.get((corner + 1) % outline.size());
	}

	private Vector3f middle(List<Vector3f> outline) {
		return outline.stream().reduce(Vector3f.ZERO, Vector3f::add).divide(outline.size());
	}
}
