package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Tech;

/**
 * Levels of all four techs. Immutable, so a race and its ship groups can safely share them.
 */
public record TechLevels(TechLevel engines, TechLevel weapons, TechLevel shields, TechLevel cargo) {

	public TechLevels() {
		this(1.0, 1.0, 1.0, 1.0);
	}

	public TechLevels(double engines, double weapons, double shields, double cargo) {
		this(
				new TechLevel(engines),
				new TechLevel(weapons),
				new TechLevel(shields),
				new TechLevel(cargo)
		);
	}

	public TechLevels(JsonNode src) {
		this(
				src.required("ENGINES").asDouble(),
				src.required("WEAPONS").asDouble(),
				src.required("SHIELDS").asDouble(),
				src.required("CARGO").asDouble()
		);
	}

	/**
	 * The higher of both levels for each tech.
	 */
	public TechLevels max(TechLevels other) {
		return new TechLevels(
				engines.max(other.engines()),
				weapons.max(other.weapons()),
				shields.max(other.shields()),
				cargo.max(other.cargo())
		);
	}

	/**
	 * These levels with one tech raised by {@code delta}.
	 */
	public TechLevels upgradedBy(Tech tech, double delta) {
		return switch (tech) {
			case ENGINES -> new TechLevels(engines.upgradedBy(delta), weapons, shields, cargo);
			case WEAPONS -> new TechLevels(engines, weapons.upgradedBy(delta), shields, cargo);
			case SHIELDS -> new TechLevels(engines, weapons, shields.upgradedBy(delta), cargo);
			case CARGO -> new TechLevels(engines, weapons, shields, cargo.upgradedBy(delta));
		};
	}

	public void serializeTo(ObjectNode target) {
		target.put("ENGINES", engines.value());
		target.put("WEAPONS", weapons.value());
		target.put("SHIELDS", shields.value());
		target.put("CARGO", cargo.value());
	}
}
