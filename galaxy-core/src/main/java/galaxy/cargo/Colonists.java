package galaxy.cargo;

import java.util.Optional;

public record Colonists(double quantity) implements Cargo {

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return switch (other) {
			case Capital capital -> Optional.empty();
			case Colonists colonists -> Optional.of(new Colonists(quantity + colonists.quantity()));
			case Materials materials -> Optional.empty();
			case EmptyCargo empty -> Optional.of(this);
		};
	}

}
