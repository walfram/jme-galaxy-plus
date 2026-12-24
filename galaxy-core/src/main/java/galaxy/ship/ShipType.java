package galaxy.ship;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.GalaxyConstants;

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
