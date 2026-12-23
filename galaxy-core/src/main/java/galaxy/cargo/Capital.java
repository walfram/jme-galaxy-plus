package galaxy.cargo;

import java.util.Optional;

public record Capital(double quantity) implements Cargo {

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return switch (other) {
			case Capital capital -> Optional.of(new Capital(quantity + capital.quantity()));
			case Colonists colonists -> Optional.empty();
			case Materials materials -> Optional.empty();
			case EmptyCargo empty -> Optional.of(this);
		};
	}

}
