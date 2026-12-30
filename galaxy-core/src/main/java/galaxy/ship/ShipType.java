package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;
import galaxy.Tech;

public record ShipType(String name, Engines engines, Weapons weapons, Shields shields, CargoBay cargoBay) {

	public ShipType(String name, Engines engines) {
		this(name, engines, new Weapons(), new Shields(), new CargoBay());
	}

	public ShipType(String name, Engines engines, Shields shields) {
		this(name, engines, new Weapons(), shields, new CargoBay());
	}

	public ShipType(String name, Engines engines, CargoBay cargoBay) {
		this(name, engines, new Weapons(), new Shields(), cargoBay);
	}

	public ShipType(String name, Engines engines, Shields shields, CargoBay cargoBay) {
		this(name, engines, new Weapons(), shields, cargoBay);
	}

	public ShipType(String name, Engines engines, Weapons weapons, Shields shields) {
  	this(name, engines, weapons, shields, new CargoBay());
	}

	public ShipType(String name, JsonNode src) {
		this(
				name,
				new Engines(src),
				new Weapons(src.required("weapons")),
				new Shields(src),
				new CargoBay(src)
		);
	}

	public ShipType(String name, CargoBay cargoBay) {
		this(name, new Engines(), new Weapons(), new Shields(), cargoBay);
	}

	/**
	 * The same design under another name.
	 */
	public ShipType renamed(String newName) {
		return new ShipType(newName, engines, weapons, shields, cargoBay);
	}

	public double speed() {
		return GalaxyConstants.SHIP_BASE_SPEED * engines.size() / mass();
	}

	public double mass() {
		return engines.mass() + weapons.mass() + shields.mass() + cargoBay.mass();
	}

	/**
	 * Tech levels a ship of this type gets when it is built or upgraded with the given levels. Port of OpenGS's
	 * {@code ShipType.adjustTech}.
	 */
	public TechLevels fitted(TechLevels available) {
		return new TechLevels(
				engines.fitted(available.engines()),
				weapons.fitted(available.weapons()),
				shields.fitted(available.shields()),
				cargoBay.fitted(available.cargo())
		);
	}

	/**
	 * Tech levels ships of this type have after an upgrade. Never lower than the current ones.
	 */
	public TechLevels upgraded(TechLevels current, TechLevels wanted) {
		return current.max(fitted(wanted));
	}

	public ShipComponent component(Tech tech) {
		return switch (tech) {
			case ENGINES -> engines;
			case WEAPONS -> weapons;
			case SHIELDS -> shields;
			case CARGO -> cargoBay;
		};
	}

	/**
	 * Whether ships of this type have the component this tech improves.
	 */
	public boolean uses(Tech tech) {
		return component(tech).mass() > 0.0;
	}

	/**
	 * Effort to upgrade one ship. Port of OpenGS's {@code ShipType.costToUpgrade}.
	 */
	public double upgradeCost(TechLevels current, TechLevels target) {
		double mass = 0.0;
		for (Tech tech : Tech.values()) {
			mass += component(tech).upgradeMass(current.level(tech), target.level(tech));
		}
		return mass * GalaxyConstants.SHIP_COST;
	}

	@Override
	public String toString() {
		return "ShipType(%s: E(%s), W(%s, %s), S(%s), C(%s)".formatted(name, engines.size(), weapons.guns(), weapons.caliber(), shields.size(), cargoBay.size());
	}

	/**
	 * Writes everything but the name, which is the key of this ship type in {@link galaxy.ShipTypes}.
	 */
	public void serializeTo(ObjectNode target) {
		engines.serializeTo(target);
		weapons.serializeTo(target.putObject("weapons"));
		shields.serializeTo(target);
		cargoBay.serializeTo(target);
	}
}
