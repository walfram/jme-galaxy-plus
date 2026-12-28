package galaxy.ship;

import galaxy.Tech;

import java.util.Optional;
import java.util.stream.Stream;

/**
 * Which ships can be designed. Port of the checks in OpenGS's {@code DefineShipType}. They count only for new designs:
 * a ship type from a saved game or another race is taken as it is.
 */
public final class DesignRules {
	private static final double SMALLEST_PART = 1.0;

	private final ShipType design;

	public DesignRules(ShipType design) {
		this.design = design;
	}

	/**
	 * What is wrong with the design, in words for the player.
	 */
	public Optional<String> problem() {
		return Stream.of(
				tooSmall("Engines", design.engines().size()),
				tooSmall("Caliber", design.weapons().caliber()),
				tooSmall("Shields", design.shields().size()),
				tooSmall("Cargo bay", design.cargoBay().size()),
				unless(design.weapons().guns() == 0 || design.weapons().caliber() > 0.0, "Guns need a caliber of at least 1"),
				unless(design.weapons().caliber() == 0.0 || design.weapons().guns() > 0, "A caliber needs at least one gun"),
				unless(Stream.of(Tech.values()).anyMatch(design::uses), "The ship needs at least one part")
		).flatMap(Optional::stream).findFirst();
	}

	private Optional<String> tooSmall(String part, double size) {
		return unless(size == 0.0 || size >= SMALLEST_PART, part + " must be 0 or at least 1");
	}

	private Optional<String> unless(boolean fine, String problem) {
		return fine ? Optional.empty() : Optional.of(problem);
	}
}
