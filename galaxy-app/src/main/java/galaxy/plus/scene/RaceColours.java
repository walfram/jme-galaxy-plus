package galaxy.plus.scene;

import com.jme3.math.ColorRGBA;
import galaxy.race.RaceId;

import java.util.List;
import java.util.Optional;

/**
 * The colour of each race on the map. With more races than colours, they start again.
 */
public final class RaceColours {
	private static final ColorRGBA FREE = new ColorRGBA().setAsSrgb(0.42f, 0.45f, 0.50f, 1f);
	// in the order of the race names of a generated game, one for each of them
	private static final List<ColorRGBA> PALETTE = List.of(
			new ColorRGBA().setAsSrgb(0.92f, 0.22f, 0.20f, 1f),
			new ColorRGBA().setAsSrgb(0.25f, 0.80f, 0.35f, 1f),
			new ColorRGBA().setAsSrgb(0.25f, 0.50f, 1.00f, 1f),
			new ColorRGBA().setAsSrgb(0.98f, 0.88f, 0.25f, 1f),
			new ColorRGBA().setAsSrgb(1.00f, 0.55f, 0.12f, 1f),
			new ColorRGBA().setAsSrgb(0.70f, 0.35f, 0.95f, 1f),
			new ColorRGBA().setAsSrgb(1.00f, 1.00f, 1.00f, 1f),
			new ColorRGBA().setAsSrgb(0.20f, 0.20f, 0.24f, 1f),
			new ColorRGBA().setAsSrgb(0.70f, 0.78f, 0.86f, 1f),
			new ColorRGBA().setAsSrgb(0.80f, 0.62f, 0.20f, 1f)
	);

	private final List<RaceId> races;

	public RaceColours(List<RaceId> races) {
		this.races = List.copyOf(races);
	}

	public ColorRGBA of(Optional<RaceId> owner) {
		return owner.map(race -> PALETTE.get(Math.floorMod(races.indexOf(race), PALETTE.size()))).orElse(FREE);
	}
}
