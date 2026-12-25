package galaxy.context;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.cargo.Capital;
import galaxy.cargo.Cargo;
import galaxy.cargo.Colonists;
import galaxy.cargo.EmptyCargo;
import galaxy.cargo.Materials;
import galaxy.planet.PlanetId;

/**
 * The planet sends all it can spare of one kind of cargo to another planet, turn after turn.
 *
 * @param cargo what to send, or {@link EmptyCargo} for empty ships; always without a quantity
 */
public record Route(Planet source, Cargo cargo, Planet destination) {

	public Route {
		cargo = cargo.share(0.0);
	}

	/**
	 * Reads what {@link #serializeTo} writes.
	 */
	public Route(JsonNode src, Planets planets) {
		this(
				planets.findById(new PlanetId(src)),
				switch (src.required("cargo").asText()) {
					case "COLONISTS" -> new Colonists();
					case "CAPITAL" -> new Capital();
					case "MATERIALS" -> new Materials();
					case "EMPTY" -> new EmptyCargo();
					default -> throw new IllegalArgumentException("Unknown cargo of a route: " + src.required("cargo"));
				},
				planets.findById(new PlanetId(src.required("destinationId").asText()))
		);
	}

	/**
	 * Routes with a lower number are served first.
	 */
	public int priority() {
		return switch (cargo) {
			case Colonists colonists -> 1;
			case Capital capital -> 2;
			case Materials materials -> 3;
			case EmptyCargo empty -> 4;
		};
	}

	public void serializeTo(ObjectNode target) {
		source.planetId().serializeTo(target);
		target.put("cargo", switch (cargo) {
			case Colonists colonists -> "COLONISTS";
			case Capital capital -> "CAPITAL";
			case Materials materials -> "MATERIALS";
			case EmptyCargo empty -> "EMPTY";
		});
		target.put("destinationId", destination.planetId().value());
	}
}
