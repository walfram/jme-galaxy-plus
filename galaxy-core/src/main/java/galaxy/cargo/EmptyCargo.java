package galaxy.cargo;

import com.fasterxml.jackson.databind.node.ObjectNode;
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

	@Override
	public void serializeTo(ObjectNode target) {
	}

	@Override
	public Materials salvage() {
		return new Materials();
	}

	@Override
	public EmptyCargo share(double fraction) {
		return this;
	}
}
