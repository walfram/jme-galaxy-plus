package galaxy.cargo;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Optional;

public record Materials(double quantity) implements Cargo {

	public Materials {
		if (quantity < 0.0) {
			throw new IllegalArgumentException("Materials cannot be negative, but got %s".formatted(quantity));
		}
	}

	public Materials() {
		this(0.0);
	}

	public Materials(JsonNode src) {
		this(src.asDouble());
	}

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return switch (other) {
			case Capital capital -> Optional.empty();
			case Colonists colonists -> Optional.empty();
			case Materials materials -> Optional.of(plus(materials));
			case EmptyCargo empty -> Optional.of(this);
		};
	}

	/**
	 * These materials and the added ones together.
	 */
	public Materials plus(Materials added) {
		return new Materials(quantity + added.quantity());
	}

	/**
	 * What is left after taking the requested materials out.
	 */
	public Materials without(Materials requested) {
		if (quantity < requested.quantity()) {
			throw new IllegalArgumentException("Cannot withdraw more materials (%s) than available (%s)".formatted(requested.quantity(), quantity));
		}

		return new Materials(quantity - requested.quantity());
	}
}
