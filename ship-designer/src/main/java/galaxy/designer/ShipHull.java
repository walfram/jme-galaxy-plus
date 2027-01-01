package galaxy.designer;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import shared.jme.mesh.Face;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The shape of every ship, without its bridge: a submarine with flat faces and an engine block at the stern. It is
 * 2 long, with its bow at +z.
 *
 * @param section with more sides, the bow and the tail are rounder too
 */
record ShipHull(HullSection section) {
	private static final float STERN = -0.86f;
	private static final float TAIL_START = -0.34f;
	private static final float TAIL_NARROWS = 0.46f;
	private static final float BOW_START = 0.66f;
	private static final float BOW = 1f;
	// less than 1 leaves a small flat face at the tip
	private static final float BOW_ROUNDED = 0.965f;

	private static final float NOZZLE_BOTTOM = -0.95f;
	private static final float NOZZLE_BOTTOM_SIZE = 0.55f;

	List<Face> body() {
		return skin(Stream.of(
				IntStream.rangeClosed(0, steps()).mapToObj(this::tail),
				Stream.of(section.at(0.1f, 1.02f)),
				IntStream.rangeClosed(0, steps()).mapToObj(this::bow)
		).flatMap(outlines -> outlines)).closed();
	}

	/**
	 * Holds the nozzle.
	 */
	List<Face> collar() {
		return skin(Stream.of(
				section.at(-0.9f, 0.68f), section.at(-0.88f, 0.74f), section.at(-0.8f, 0.74f), section.at(-0.78f, 0.66f))).closed();
	}

	/**
	 * Hollow, from its bottom over the edge at the back to the collar.
	 */
	List<Face> nozzle() {
		return skin(Stream.of(
				nozzleBottom(), section.at(-1f, 0.53f), section.at(-1f, 0.62f), section.at(-0.93f, 0.7f), section.at(-0.89f, 0.6f))).sides();
	}

	/**
	 * What glows in the nozzle.
	 */
	List<Face> glow() {
		return skin(Stream.of(nozzleBottom())).start();
	}

	private Skin skin(Stream<List<Vector3f>> outlines) {
		return new Skin(outlines.toList());
	}

	private List<Vector3f> nozzleBottom() {
		return section.at(NOZZLE_BOTTOM, NOZZLE_BOTTOM_SIZE);
	}

	private int steps() {
		return section.sides() / 4 + 1;
	}

	private List<Vector3f> tail(int step) {
		float left = 1f - (float) step / steps();
		return section.at(FastMath.interpolateLinear(left, TAIL_START, STERN), 1f - TAIL_NARROWS * FastMath.pow(left, 1.6f));
	}

	/**
	 * The steps are shorter towards the tip, where the bow is rounder.
	 */
	private List<Vector3f> bow(int step) {
		float way = FastMath.sin(FastMath.HALF_PI * step / steps());
		float size = FastMath.pow(1f - FastMath.pow(BOW_ROUNDED * way, 2.3f), 1f / 1.9f);
		return section.at(FastMath.interpolateLinear(way, BOW_START, BOW), size);
	}
}
