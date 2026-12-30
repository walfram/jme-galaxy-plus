package galaxy.plus.snapshot.draft;

import galaxy.ship.CargoBay;
import galaxy.ship.DesignRules;
import galaxy.ship.Engines;
import galaxy.ship.Shields;
import galaxy.ship.ShipType;
import galaxy.ship.Weapons;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * A ship design the player is working on, just as they typed it, so it may make no sense yet.
 *
 * @param parts the text for each part
 */
public record DesignDraft(String name, Map<ShipPart, String> parts) {
	public DesignDraft {
		parts = Map.copyOf(parts);
	}

	/**
	 * The smallest ship that can fly, without a name.
	 */
	public DesignDraft() {
		this("", Map.of(ShipPart.ENGINES, "1"));
	}

	/**
	 * The parts of another design. It has no name, because two designs can't share one.
	 */
	public DesignDraft(ShipType source) {
		this("", Map.of(
				ShipPart.ENGINES, new PartSize(source.engines().size()).text(),
				ShipPart.GUNS, String.valueOf(source.weapons().guns()),
				ShipPart.CALIBER, new PartSize(source.weapons().caliber()).text(),
				ShipPart.SHIELDS, new PartSize(source.shields().size()).text(),
				ShipPart.CARGO, new PartSize(source.cargoBay().size()).text()));
	}

	public String text(ShipPart part) {
		return parts.getOrDefault(part, "0");
	}

	public DesignDraft named(String newName) {
		return new DesignDraft(newName, parts);
	}

	public DesignDraft with(ShipPart part, String text) {
		Map<ShipPart, String> changed = new EnumMap<>(ShipPart.class);
		changed.putAll(parts);
		changed.put(part, text);
		return new DesignDraft(name, changed);
	}

	/**
	 * With one part bigger or smaller, but never below 0.
	 */
	public DesignDraft changed(ShipPart part, int by) {
		return with(part, new PartSize(Math.max(0.0, number(part) + by)).text());
	}

	/**
	 * The design as far as it can be read. What can't be read counts as 0.
	 */
	public ShipType design() {
		return new ShipType(
				new TypedName(name).value(),
				new Engines(number(ShipPart.ENGINES)),
				new Weapons((int) number(ShipPart.GUNS), number(ShipPart.CALIBER)),
				new Shields(number(ShipPart.SHIELDS)),
				new CargoBay(number(ShipPart.CARGO)));
	}

	/**
	 * Why the design can't be saved, if it can't. Whether the name is still free is not checked here.
	 */
	public Optional<String> problem() {
		return Stream.of(ShipPart.values()).filter(part -> !part.accepts(text(part))).map(ShipPart::hint).findFirst()
				.or(() -> new DesignRules(design()).problem())
				.or(this::nameProblem);
	}

	private Optional<String> nameProblem() {
		return name.isBlank() ? Optional.of("Give the design a name") : new TypedName(name).problem();
	}

	private double number(ShipPart part) {
		return part.accepts(text(part)) ? Double.parseDouble(text(part).strip()) : 0.0;
	}
}
