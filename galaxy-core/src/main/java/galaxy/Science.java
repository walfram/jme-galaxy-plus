package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.Map;
import java.util.stream.Collectors;

public record Science(String name, Map<Tech, Double> ratios) {

	public Science(String name, JsonNode src) {
		this(
				name,
				src.propertyStream().collect(Collectors.toUnmodifiableMap(
						ratio -> Tech.valueOf(ratio.getKey()),
						ratio -> ratio.getValue().asDouble()
				))
		);
	}

	public String productionName() {
		return "%s-%s".formatted(getClass().getSimpleName(), name);
	}

	/**
	 * Writes everything but the name, which is the key of this science in {@link Sciences}.
	 */
	public void serializeTo(ObjectNode target) {
		ratios.forEach((tech, ratio) -> target.put(tech.name(), ratio));
	}
}
