package galaxy.plus.snapshot;

import galaxy.Race;
import galaxy.ship.ShipGroup;
import galaxy.ship.ShipType;
import galaxy.ship.TechLevels;

import java.util.List;

/**
 * How good a single ship is.
 */
public record ShipFigures(double mass, double speed, double attack, double defence, double capacity) {

	/**
	 * Of a ship that would be built now, by a race with these tech levels.
	 */
	public ShipFigures(ShipType design, TechLevels levels) {
		this(new ShipGroup(new Race("designer"), design, design.fitted(levels)));
	}

	private ShipFigures(ShipGroup ship) {
		this(
				ship.mass(),
				// a design that isn't finished may have no mass yet
				ship.mass() > 0.0 ? ship.speed() : 0.0,
				ship.attackValue(),
				ship.mass() > 0.0 ? ship.defenceValue() : 0.0,
				ship.cargoCapacity()
		);
	}

	public List<Fact> lines() {
		return List.of(
				number("Mass", mass),
				number("Speed", speed),
				number("Attack", attack),
				number("Defence", defence),
				number("Cargo it can carry", capacity)
		);
	}

	private Fact number(String name, double value) {
		return new Fact(name, new Amount(value).text());
	}
}
