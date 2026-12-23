package galaxy.cargo;

import java.util.Optional;

public record EmptyCargo() implements Cargo {

	@Override
	public double quantity() {
		return 0.0;
	}

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return Optional.of(other);
	}

}
