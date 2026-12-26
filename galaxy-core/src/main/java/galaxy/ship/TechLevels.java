package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonNumber;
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
				new JsonNumber(src, "ENGINES").amount(),
				new JsonNumber(src, "WEAPONS").amount(),
				new JsonNumber(src, "SHIELDS").amount(),
				new JsonNumber(src, "CARGO").amount()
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
		return with(tech, level(tech).upgradedBy(delta));
	}

	public TechLevel level(Tech tech) {
		return switch (tech) {
			case ENGINES -> engines;
			case WEAPONS -> weapons;
			case SHIELDS -> shields;
			case CARGO -> cargo;
		};
	}

	/**
	 * These levels with one of them replaced.
	 */
	public TechLevels with(Tech tech, TechLevel level) {
		return switch (tech) {
			case ENGINES -> new TechLevels(level, weapons, shields, cargo);
			case WEAPONS -> new TechLevels(engines, level, shields, cargo);
			case SHIELDS -> new TechLevels(engines, weapons, level, cargo);
			case CARGO -> new TechLevels(engines, weapons, shields, level);
		};
	}

	/**
	 * The levels reached when only a share of the effort for the whole upgrade is spent.
	 */
	public TechLevels partlyUpgradedTo(TechLevels target, double share) {
		return new TechLevels(
				engines.partlyUpgradedTo(target.engines(), share),
				weapons.partlyUpgradedTo(target.weapons(), share),
				shields.partlyUpgradedTo(target.shields(), share),
				cargo.partlyUpgradedTo(target.cargo(), share)
		);
	}

	public void serializeTo(ObjectNode target) {
		target.put("ENGINES", engines.value());
		target.put("WEAPONS", weapons.value());
		target.put("SHIELDS", shields.value());
		target.put("CARGO", cargo.value());
	}
}
