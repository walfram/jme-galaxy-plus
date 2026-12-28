package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import galaxy.ship.ShipType;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ShipTypes {

	private final Map<String, ShipType> shipTypes;

	public ShipTypes(Map<String, ShipType> shipTypes) {
		this.shipTypes = new HashMap<>(shipTypes);
	}

	public ShipTypes(JsonNode src) {
		this(
				new JsonChildren(src, "shipTypes").fields().map(field -> new ShipType(field.getKey(), field.getValue())).toList()
		);
	}

	public ShipTypes(List<ShipType> shipTypes) {
		this(
				shipTypes.stream()
						.collect(
								Collectors.toUnmodifiableMap(
										ShipType::name,
										Function.identity()
								)
						)
		);
	}

	public ShipTypes() {
		this(new HashMap<>());
	}

	public ShipType findByName(String shipTypeName) {
		return Optional.ofNullable(shipTypes.get(shipTypeName))
				.orElseThrow(() -> new IllegalArgumentException("Unknown ship type %s".formatted(shipTypeName)));
	}

	/**
	 * Whether exactly this ship type is defined, not just another one of the same name.
	 */
	public boolean contains(ShipType shipType) {
		return shipType.equals(shipTypes.get(shipType.name()));
	}

	/**
	 * Sorted by name.
	 */
	public List<ShipType> all() {
		return shipTypes.values().stream().sorted(Comparator.comparing(ShipType::name)).toList();
	}

	public int size() {
		return shipTypes.size();
	}

	/**
	 * @throws IllegalArgumentException if the name is blank
	 * @throws IllegalStateException if the name is already in use
	 */
	public void add(ShipType shipType) {
		if (shipType.name().isBlank()) {
			throw new IllegalArgumentException("A ship type needs a name");
		}
		if (shipTypes.containsKey(shipType.name())) {
			throw new IllegalStateException("Ship type %s is already defined".formatted(shipType.name()));
		}

		shipTypes.put(shipType.name(), shipType);
	}

	/**
	 * Takes over the design of another race's ship type. If its name belongs to a different design here, the
	 * new one gets a number, such as {@code Drone_2}. Port of OpenGS's {@code ShipType.cloneShipType}.
	 *
	 * @return the ship type with this design, under its name here
	 */
	public ShipType adopt(ShipType foreign) {
		ShipType wanted = foreign;
		for (int number = 2; shipTypes.containsKey(wanted.name()) && !contains(wanted); number++) {
			wanted = foreign.renamed(foreign.name() + "_" + number);
		}
		shipTypes.putIfAbsent(wanted.name(), wanted);
		return wanted;
	}

	/**
	 * Gives a ship type another name. Spaces around the name don't count. If the same design already has this
	 * name, the two become one.
	 *
	 * @return the ship type under its new name
	 * @throws IllegalArgumentException if exactly this one isn't defined, or the name is blank
	 * @throws IllegalStateException if a different design has this name
	 */
	public ShipType rename(ShipType shipType, String newName) {
		ShipType renamed = shipType.renamed(newName.strip());
		if (renamed.name().isEmpty()) {
			throw new IllegalArgumentException("Ship type %s needs a name".formatted(shipType.name()));
		}
		if (shipTypes.containsKey(renamed.name()) && !contains(renamed)) {
			throw new IllegalStateException("Ship type %s is already defined with a different design".formatted(renamed.name()));
		}

		remove(shipType);
		shipTypes.put(renamed.name(), renamed);
		return renamed;
	}

	/**
	 * @throws IllegalArgumentException if exactly this one isn't defined
	 */
	public void remove(ShipType shipType) {
		if (!contains(shipType)) {
			throw new IllegalArgumentException("Unknown ship type %s".formatted(shipType.name()));
		}

		shipTypes.remove(shipType.name());
	}

	public void serializeTo(ObjectNode target) {
		shipTypes.values().forEach(shipType -> shipType.serializeTo(target.putObject(shipType.name())));
	}
}
