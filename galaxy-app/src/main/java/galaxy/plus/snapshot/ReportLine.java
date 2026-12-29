package galaxy.plus.snapshot;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.Planet;
import galaxy.context.Visibility;
import galaxy.planet.PlanetId;

import java.util.Optional;

/**
 * One thing that happened in a turn.
 *
 * @param planet where, or empty if it didn't happen at a planet
 * @param place  the planet's name, its number if the player doesn't know the name, or an empty text
 */
public record ReportLine(Optional<PlanetId> planet, String place, String text, Importance importance) {

	ReportLine(Planet planet, Visibility sight, String text, Importance importance) {
		this(Optional.of(planet.planetId()), sight.nameOf(planet), text, importance);
	}

	/**
	 * Something that concerns the whole game.
	 */
	ReportLine(String text) {
		this(Optional.empty(), "", text, Importance.OWN);
	}

	/**
	 * @throws IllegalArgumentException if something is missing or wrong
	 */
	ReportLine(JsonNode source) {
		this(
				source.has("planetId") ? Optional.of(new PlanetId(source)) : Optional.empty(),
				source.required("place").asText(),
				source.required("text").asText(),
				Importance.valueOf(source.required("importance").asText())
		);
	}

	void serializeTo(ObjectNode target) {
		planet.ifPresent(id -> id.serializeTo(target));
		target.put("place", place);
		target.put("text", text);
		target.put("importance", importance.name());
	}

	public boolean concernsPlayer() {
		return importance != Importance.OTHERS;
	}

	public enum Importance {
		/** The player was attacked or attacked somebody. */
		URGENT,
		/** The player should know, but it can wait. */
		OWN,
		/** Only other races took part. */
		OTHERS
	}
}
