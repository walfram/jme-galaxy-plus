package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
				src.propertyStream().map(field -> new ShipType(field.getKey(), field.getValue())).toList()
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

	public int size() {
		return shipTypes.size();
	}

	public void add(ShipType shipType) {
		shipTypes.put(shipType.name(), shipType);
	}

	public void serializeTo(ObjectNode target) {
		shipTypes.values().forEach(shipType -> shipType.serializeTo(target.putObject(shipType.name())));
	}
}
