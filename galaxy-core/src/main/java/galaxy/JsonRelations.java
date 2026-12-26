package galaxy;

import com.fasterxml.jackson.databind.JsonNode;
import common.JsonChildren;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads the relations of a race from a saved game. Both lists may be missing.
 */
final class JsonRelations {

	private final JsonNode race;

	JsonRelations(JsonNode race) {
		this.race = race;
	}

	Relations parse() {
		Map<RaceId, Diplomacy> declared = new LinkedHashMap<>();
		new JsonChildren(race.path("alliances"), "alliances").items().forEach(ally -> declared.put(new RaceId(ally.asText()), Diplomacy.PEACE));
		new JsonChildren(race.path("guards"), "guards").items().forEach(guarded -> {
			RaceId other = new RaceId(guarded.asText());
			if (declared.put(other, Diplomacy.GUARD) == Diplomacy.PEACE) {
				throw new IllegalArgumentException("Race %s is listed in both alliances and guards".formatted(other.value()));
			}
		});
		return new Relations(declared);
	}
}
