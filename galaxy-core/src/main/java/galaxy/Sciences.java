package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;

import java.util.Comparator;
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
		this(new JsonChildren(src, "sciences").fields().map(field -> new Science(field.getKey(), field.getValue())).toList());
	}

	public Sciences() {
		this(Map.of());
	}

	public Science findByName(String scienceName) {
		return Optional.ofNullable(sciences.get(scienceName))
				.orElseThrow(() -> new IllegalArgumentException("Unknown science %s".formatted(scienceName)));
	}

	/**
	 * Whether exactly this science is defined, not just another one of the same name.
	 */
	public boolean contains(Science science) {
		return science.equals(sciences.get(science.name()));
	}

	/**
	 * Sorted by name.
	 */
	public List<Science> all() {
		return sciences.values().stream().sorted(Comparator.comparing(Science::name)).toList();
	}

	public int size() {
		return sciences.size();
	}

	/**
	 * @throws IllegalArgumentException if the name is blank
	 * @throws IllegalStateException if the name is already in use
	 */
	public void add(Science science) {
		if (science.name().isBlank()) {
			throw new IllegalArgumentException("A science needs a name");
		}
		if (sciences.containsKey(science.name())) {
			throw new IllegalStateException("Science %s is already defined".formatted(science.name()));
		}

		sciences.put(science.name(), science);
	}

	/**
	 * @throws IllegalArgumentException if exactly this one isn't defined
	 */
	public void remove(Science science) {
		if (!contains(science)) {
			throw new IllegalArgumentException("Unknown science %s".formatted(science.name()));
		}

		sciences.remove(science.name());
	}

	public void serializeTo(ObjectNode target) {
		sciences.values().forEach(science -> science.serializeTo(target.putObject(science.name())));
	}
}
