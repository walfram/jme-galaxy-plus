package galaxy.cargo;

import com.fasterxml.jackson.databind.node.ObjectNode;
import common.ValidAmount;
import java.util.Optional;

public record Colonists(double quantity) implements Cargo {

	public Colonists {
		quantity = new ValidAmount("Colonists", quantity).value();
	}

	public Colonists() {
		this(0.0);
	}

	@Override
	public Optional<Cargo> combinedWith(Cargo other) {
		return switch (other) {
			case Capital capital -> Optional.empty();
			case Colonists colonists -> Optional.of(new Colonists(quantity + colonists.quantity()));
			case Materials materials -> Optional.empty();
			case EmptyCargo empty -> Optional.of(this);
		};
	}

	@Override
	public void serializeTo(ObjectNode target) {
		target.putObject("cargo")
				.put("type", "COLONISTS")
				.put("quantity", quantity);
	}

	@Override
	public Materials salvage() {
		return new Materials();
	}

	@Override
	public Colonists share(double fraction) {
		return new Colonists(quantity * fraction);
	}
}
