package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import common.JsonChildren;
import common.JsonNumber;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * A mix of techs researched together. Only the proportions of the ratios matter, so they don't have
 * to add up to 1.
 */
public record Science(String name, Map<Tech, Double> ratios) {

	public Science {
		ratios = Map.copyOf(ratios);

		if (!ratios.values().stream().allMatch(ratio -> ratio >= 0.0 && ratio <= GalaxyConstants.MAX_SCIENCE_RATIO)) {
			throw new IllegalArgumentException("Ratios of science %s must be from 0 to %s, but got %s".formatted(name, GalaxyConstants.MAX_SCIENCE_RATIO, ratios));
		}

		if (ratios.values().stream().noneMatch(ratio -> ratio > 0.0)) {
			throw new IllegalArgumentException("Science %s needs at least one tech with a ratio above 0".formatted(name));
		}
	}

	public Science(String name, JsonNode src) {
		this(
				name,
				new JsonChildren(src, "science " + name).fields().collect(Collectors.toUnmodifiableMap(
						ratio -> Tech.valueOf(ratio.getKey()),
						ratio -> new JsonNumber(src, ratio.getKey()).amount()
				))
		);
	}

	/**
	 * Raises the race's techs, splitting the levels between them by ratio.
	 *
	 * @param levels how much a single tech would rise if it got all the effort
	 */
	public void research(Race race, double levels) {
		double sum = ratios.values().stream().mapToDouble(Double::doubleValue).sum();
		ratios.forEach((tech, ratio) -> race.research(tech, levels * ratio / sum));
	}

	/**
	 * Writes everything but the name, which is the key of this science in {@link Sciences}.
	 */
	public void serializeTo(ObjectNode target) {
		ratios.forEach((tech, ratio) -> target.put(tech.name(), ratio));
	}
}
