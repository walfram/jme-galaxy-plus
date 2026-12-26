package galaxy.victory;

import com.fasterxml.jackson.databind.JsonNode;
import common.JsonNumber;

/**
 * All victory conditions a game can have, by the names used in settings and saved games.
 */
public final class VictoryConditions {

	/**
	 * @param share needed by every condition but {@link NoVictory}
	 */
	public VictoryCondition named(String name, RequiredShare share) {
		return switch (name) {
			case AllianceVictory.NAME -> new AllianceVictory(share);
			case SingleVictory.NAME -> new SingleVictory(share);
			case ElectedVictory.NAME -> new ElectedVictory(share);
			case NoVictory.NAME -> new NoVictory();
			default -> throw new IllegalArgumentException("Unknown victory condition '%s'; known are %s, %s, %s and %s".formatted(
					name, AllianceVictory.NAME, SingleVictory.NAME, ElectedVictory.NAME, NoVictory.NAME));
		};
	}

	/**
	 * Reads what {@link VictoryCondition#serializeTo} writes.
	 */
	public VictoryCondition saved(JsonNode src) {
		String name = src.required("condition").asText();
		return name.equals(NoVictory.NAME)
				? new NoVictory()
				: named(name, new RequiredShare(new JsonNumber(src, "share").value()));
	}
}
