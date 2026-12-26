package galaxy.cargo;

import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import java.util.Optional;

public record Capital(double quantity) implements Cargo {

	public Capital {
		quantity = new ValidAmount("Capital", quantity).value();
	}

	public Capital() {
		this(0.0);
	}

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return switch (other) {
			case Capital capital -> Optional.of(new Capital(quantity + capital.quantity()));
			case Colonists colonists -> Optional.empty();
			case Materials materials -> Optional.empty();
			case EmptyCargo empty -> Optional.of(this);
		};
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.putObject("cargo")
				.put("type", "CAPITAL")
				.put("quantity", quantity);
	}

	@Override
	public Materials salvage() {
		return new Materials(quantity);
	}

	@Override
	public Capital share(double fraction) {
		return new Capital(quantity * fraction);
	}
}
