package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class Sciences {

	private final Map<String, Science> sciences;

	public Sciences(Map<String, Science> sciences) {
		this.sciences = new HashMap<>(sciences);
	}

	public Sciences(List<Science> sciences) {
		this(sciences.stream().collect(Collectors.toUnmodifiableMap(Science::name, Function.identity())));
	}

	public Sciences(JsonNode src) {
		this(src.propertyStream().map(field -> new Science(field.getKey(), field.getValue())).toList());
	}

	public Sciences() {
		this(Map.of());
	}

	public Science findByName(String scienceName) {
		return Optional.ofNullable(sciences.get(scienceName))
				.orElseThrow(() -> new IllegalArgumentException("Unknown science %s".formatted(scienceName)));
	}

	public int size() {
		return sciences.size();
	}

	public void add(Science science) {
		sciences.put(science.name(), science);
	}

	public void serializeTo(ObjectNode target) {
		sciences.values().forEach(science -> science.serializeTo(target.putObject(science.name())));
	}
}
