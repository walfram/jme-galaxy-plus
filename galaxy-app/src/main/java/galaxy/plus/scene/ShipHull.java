package galaxy.plus.scene;

import com.jme3.math.FastMath;
import com.jme3.math.Vector3f;
import galaxy.plus.scene.RoundBody.Ring;
import galaxy.ship.ShipType;
import shared.jme.mesh.Face;

import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The shape of a ship: a cigar with few faces, 2 long, with its nose at +z. A part of the ship is larger the more of
 * its mass it takes: engines at the stern, collars for the shields, and a thick belly for cargo. Guns are barrels
 * around the hull, larger for a larger caliber.
 */
public record ShipHull(ShipType design) {
	private static final int SIDES = 10;
	private static final int BARREL_SIDES = 6;

	private static final float SHORTEST = 1.7f;
	private static final float LONGEST = 13f;

	// the hull is equally thick between these two, so that guns and collars fit there
	private static final float BELLY_START = -0.35f;
	private static final float BELLY_END = 0.4f;
	private static final List<Float> COLLARS = List.of(-0.21f, -0.03f, 0.15f);
	private static final List<Float> GUN_RINGS = List.of(0.3f, 0.12f, -0.06f, -0.24f);
	private static final int GUNS_PER_RING = 10;
	private static final double LARGE_CALIBER = 30.0;

	/**
	 * How long the ship is beside others. A ship with 8 times the mass is twice as long, within limits.
	 */
	public float length() {
		return FastMath.clamp(SHORTEST * (float) Math.cbrt(design.mass()), SHORTEST, LONGEST);
	}

	public List<Face> body() {
		float belly = bellyRadius();
		float stern = sternRadius();
		return new RoundBody(SIDES, -1f, List.of(
				new Ring(-1f, stern * 0.7f),
				new Ring(-0.65f, Math.max(stern, belly * 0.8f)),
				new Ring(BELLY_START, belly),
				new Ring(BELLY_END, belly),
				new Ring(0.75f, belly * 0.62f)
		), 1f).faces();
	}

	/**
	 * Empty for a ship that can't fly.
	 */
	public List<Face> nozzle() {
		if (design.engines().mass() == 0.0) {
			return List.of();
		}
		float radius = sternRadius();
		return new RoundBody(SIDES, -1.05f, List.of(new Ring(-1.2f, radius), new Ring(-0.98f, radius * 0.6f)), -0.98f).faces();
	}

	/**
	 * Empty for a ship without shields.
	 */
	public List<Face> collars() {
		if (design.shields().mass() == 0.0) {
			return List.of();
		}
		float edge = bellyRadius() + 0.01f;
		float top = edge + 0.1f * share(design.shields().mass());
		RoundBody collar = new RoundBody(SIDES, -0.06f, List.of(
				new Ring(-0.06f, edge), new Ring(-0.035f, top), new Ring(0.035f, top), new Ring(0.06f, edge)), 0.06f);
		return COLLARS.stream().flatMap(z -> collar.facesAt(new Vector3f(0f, 0f, z)).stream()).toList();
	}

	/**
	 * One barrel for each gun, but no more than fit on the hull.
	 */
	public List<Face> barrels() {
		int guns = design.weapons().caliber() == 0.0 ? 0 : Math.min(design.weapons().guns(), GUNS_PER_RING * GUN_RINGS.size());
		return IntStream.range(0, GUN_RINGS.size()).boxed()
				.flatMap(ring -> barrels(GUN_RINGS.get(ring), Math.clamp(guns - ring * GUNS_PER_RING, 0, GUNS_PER_RING)))
				.toList();
	}

	private Stream<Face> barrels(float z, int guns) {
		float power = (float) Math.min(1.0, Math.cbrt(design.weapons().caliber() / LARGE_CALIBER));
		float radius = 0.01f + 0.035f * power;
		float length = 0.1f + 0.35f * power;
		RoundBody barrel = new RoundBody(BARREL_SIDES, -0.08f, List.of(
				new Ring(-0.08f, radius * 1.7f), new Ring(0.04f, radius * 1.7f), new Ring(0.05f, radius), new Ring(length, radius)), length);
		// a single one is on top, two are at the sides
		float first = guns % 2 == 0 ? FastMath.HALF_PI + FastMath.PI / Math.max(1, guns) : FastMath.HALF_PI;
		float distance = bellyRadius() + radius;
		return IntStream.range(0, guns).mapToObj(i -> first + FastMath.TWO_PI * i / guns)
				.flatMap(angle -> barrel.facesAt(new Vector3f(distance * FastMath.cos(angle), distance * FastMath.sin(angle), z)).stream());
	}

	private float bellyRadius() {
		return 0.16f + 0.2f * share(design.cargoBay().mass());
	}

	private float sternRadius() {
		return 0.1f + 0.15f * share(design.engines().mass());
	}

	/**
	 * From 0 to 1. The root makes small parts easier to see.
	 */
	private float share(double mass) {
		return mass == 0.0 ? 0f : (float) Math.sqrt(mass / design.mass());
	}
}
