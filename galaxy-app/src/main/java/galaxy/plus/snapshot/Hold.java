package galaxy.plus.snapshot;

import galaxy.GalaxyConstants;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.ship.ShipGroup;

import java.util.Optional;

/**
 * The cargo bays of a ship group, all together.
 *
 * @param smallest the least that can be loaded
 * @param isOpen   whether the group is where it can load and unload
 */
public record Hold(double capacity, double smallest, Cargo cargo, boolean isOpen) {

	public Hold(ShipGroup group, boolean isOpen) {
		this(group.cargoCapacity(), GalaxyConstants.SMALLEST_CARGO * group.groupSize(), group.cargo(), isOpen);
	}

	/**
	 * Whether there is room for these goods. Ships carry only one kind at a time.
	 */
	public boolean takes(Goods goods) {
		return isOpen && capacity > 0.0 && capacity - cargo.quantity() >= smallest && cargo.combinedWith(goods.cargo(0.0)).isPresent();
	}

	public boolean hasColonists() {
		return cargo instanceof Colonists;
	}

	/**
	 * What is on board, such as "12.50 colonists", or empty if nothing is.
	 */
	public Optional<String> text() {
		return switch (cargo) {
			case Colonists loaded -> Optional.of(amount() + " colonists");
			case Capital loaded -> Optional.of(amount() + " capital");
			case Materials loaded -> Optional.of(amount() + " materials");
			case EmptyCargo nothing -> Optional.empty();
		};
	}

	private String amount() {
		return new Amount(cargo.quantity()).text();
	}
}
