package galaxy.cargo;

import com.fasterxml.jackson.databind.JsonNode;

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
	public Materials add(Cargo other) {
		if (other instanceof Materials) {
			return new Materials(quantity + other.quantity());
		}

		throw new IllegalArgumentException("Cannot load different cargo types");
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
