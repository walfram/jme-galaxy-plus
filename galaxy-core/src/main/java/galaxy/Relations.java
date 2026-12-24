package galaxy;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import galaxy.race.RaceId;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A race's relations to other races. It is at war with every race it has declared nothing else to.
 */
public final class Relations {

	/** Only relations other than war. */
	private final Map<RaceId, Diplomacy> declared = new LinkedHashMap<>();

	public Relations() {
		this(Map.of());
	}

	public Relations(Map<RaceId, Diplomacy> declared) {
		declared.forEach(this::declare);
	}

	public void declare(RaceId other, Diplomacy diplomacy) {
		if (diplomacy == Diplomacy.WAR) {
			declared.remove(other);
		} else {
			declared.put(other, diplomacy);
		}
	}

	public Diplomacy statusWith(RaceId other) {
		return declared.getOrDefault(other, Diplomacy.WAR);
	}

	/**
	 * Writes one list of race IDs per kind of relation, in the form {@link JsonRelations} reads.
	 */
	public void serializeTo(ObjectNode target) {
		ArrayNode alliances = target.putArray("alliances");
		ArrayNode guards = target.putArray("guards");
		declared.forEach((other, diplomacy) ->
				(diplomacy == Diplomacy.GUARD ? guards : alliances).add(other.value()));
	}
}
